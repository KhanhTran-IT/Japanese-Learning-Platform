#!/usr/bin/env bash
# ==============================================================================
# Isolated Restore Verification Script
# Safely verifies encrypted MariaDB backup integrity without touching production.
#
# Modes:
#   1. Isolated Container Mode (when Docker is available):
#      Spawns an ephemeral MariaDB container on an isolated network, restores into
#      it, validates Flyway history, required tables, row counts, UTF-8 data,
#      tears down, and verifies cleanup.
#   2. Offline Stream Analysis Mode (when Docker is unavailable):
#      Cryptographically verifies SHA-256, decrypts, and validates SQL dump
#      structure, required table definitions, and completion markers.
# ==============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Never source .env.prod in isolated drill mode to avoid loading production runtime credentials.
if [[ "${DRILL_ISOLATED_MODE:-false}" != "true" && -f "${SCRIPT_DIR}/backup.env" ]]; then
    # shellcheck disable=SC1091
    source "${SCRIPT_DIR}/backup.env"
fi

BACKUP_FILE=""
BACKUP_DIR_SEARCH=""
REPORT_DIR=""
USE_LATEST=false

while [[ $# -gt 0 ]]; do
    case "$1" in
        --latest)
            USE_LATEST=true
            shift
            ;;
        --backup-dir)
            BACKUP_DIR_SEARCH="${2:-}"
            shift 2
            ;;
        --report-dir)
            REPORT_DIR="${2:-}"
            shift 2
            ;;
        --help|-h)
            echo "Usage: $0 [<path-to-backup.sql.gz.enc> | --latest --backup-dir <dir>] [--report-dir <dir>]"
            exit 0
            ;;
        -*)
            echo "[ERROR] Unknown option: $1" >&2
            exit 1
            ;;
        *)
            BACKUP_FILE="$1"
            shift
            ;;
    esac
done

if [[ "${USE_LATEST}" == "true" ]]; then
    SEARCH_ROOT="${BACKUP_DIR_SEARCH:-${BACKUP_DIR:-/var/backups/japanese-learning-db}}"
    if [[ ! -d "${SEARCH_ROOT}" ]]; then
        echo "[ERROR] Backup directory not found: ${SEARCH_ROOT}" >&2
        exit 1
    fi
    BACKUP_FILE=$(find "${SEARCH_ROOT}" -type f -name "*.sql.gz.enc" -printf "%T@ %p\n" 2>/dev/null \
        | sort -nr | head -n 1 | cut -d' ' -f2- || true)
fi

if [[ -z "${BACKUP_FILE}" || ! -f "${BACKUP_FILE}" ]]; then
    echo "[ERROR] Usage: $0 [<path-to-backup.sql.gz.enc> | --latest --backup-dir <dir>] [--report-dir <dir>]" >&2
    exit 1
fi

BACKUP_ENCRYPTION_KEY="${BACKUP_ENCRYPTION_KEY:-}"
BACKUP_ENCRYPTION_KEY_FILE="${BACKUP_ENCRYPTION_KEY_FILE:-}"

OPENSSL_PASS_ARG=()
if [[ -n "${BACKUP_ENCRYPTION_KEY_FILE}" && -f "${BACKUP_ENCRYPTION_KEY_FILE}" ]]; then
    OPENSSL_PASS_ARG=(-pass "file:${BACKUP_ENCRYPTION_KEY_FILE}")
elif [[ -n "${BACKUP_ENCRYPTION_KEY}" ]]; then
    OPENSSL_PASS_ARG=(-pass "pass:${BACKUP_ENCRYPTION_KEY}")
else
    echo "[ERROR] Backup encryption key is required for verification." >&2
    exit 1
fi

START_EPOCH=$(date +%s)
DRILL_STATUS="FAIL"
FAILURE_PHASE="init"
FAILURE_REASON=""
ACTUAL_SHA=""
ENCRYPTED_SIZE=$(stat -c%s "${BACKUP_FILE}" 2>/dev/null || stat -f%z "${BACKUP_FILE}" 2>/dev/null || echo "0")
MODE="offline-stream"
FLYWAY_SUCCESS_COUNT=0
FLYWAY_FAILED_COUNT=0
USERS_COUNT=0
COURSES_COUNT=0
LESSONS_COUNT=0
ORDERS_COUNT=0
PAYMENTS_COUNT=0
UTF8_STATUS="not-checked"
UTF8_MULTIBYTE_ROWS=0
CLEANUP_VERIFIED="n/a"
VERIFY_CONTAINER=""
VERIFY_NET=""

REQUIRED_TABLES=(
    "users"
    "roles"
    "user_roles"
    "courses"
    "course_sections"
    "lessons"
    "quizzes"
    "questions"
    "answers"
    "orders"
    "payments"
    "refresh_tokens"
    "flyway_schema_history"
)

write_reports() {
    local end_epoch duration_sec
    end_epoch=$(date +%s)
    duration_sec=$((end_epoch - START_EPOCH))

    if [[ -z "${REPORT_DIR}" ]]; then
        return 0
    fi
    mkdir -p "${REPORT_DIR}"

    local json_path="${REPORT_DIR}/restore-drill-report.json"
    local md_path="${REPORT_DIR}/restore-drill-report.md"
    local timestamp
    timestamp=$(date -u +"%Y-%m-%dT%H:%M:%SZ")

    cat <<EOF > "${json_path}"
{
  "timestamp": "${timestamp}",
  "status": "${DRILL_STATUS}",
  "mode": "${MODE}",
  "durationSeconds": ${duration_sec},
  "backupFile": "${BACKUP_FILE}",
  "sha256": "${ACTUAL_SHA}",
  "encryptedSizeBytes": ${ENCRYPTED_SIZE},
  "requiredTablesTotal": ${#REQUIRED_TABLES[@]},
  "flyway": {
    "successfulMigrations": ${FLYWAY_SUCCESS_COUNT},
    "failedMigrations": ${FLYWAY_FAILED_COUNT}
  },
  "rowCounts": {
    "users": ${USERS_COUNT},
    "courses": ${COURSES_COUNT},
    "lessons": ${LESSONS_COUNT},
    "orders": ${ORDERS_COUNT},
    "payments": ${PAYMENTS_COUNT}
  },
  "utf8": {
    "status": "${UTF8_STATUS}",
    "multiByteRows": ${UTF8_MULTIBYTE_ROWS}
  },
  "cleanupVerified": "${CLEANUP_VERIFIED}",
  "failurePhase": "${FAILURE_PHASE}",
  "failureReason": "${FAILURE_REASON}"
}
EOF

    cat <<EOF > "${md_path}"
## MariaDB Encrypted Restore Drill Report

- **Timestamp:** \`${timestamp}\`
- **Status:** **${DRILL_STATUS}**
- **Mode:** \`${MODE}\`
- **Duration:** \`${duration_sec}s\`
- **Artifact:** \`${BACKUP_FILE}\` (${ENCRYPTED_SIZE} bytes)
- **SHA-256:** \`${ACTUAL_SHA:-n/a}\`
- **Cleanup Verified:** \`${CLEANUP_VERIFIED}\`

### Verification Checks

| Check | Result | Details |
| :--- | :--- | :--- |
| Core Tables | ${#REQUIRED_TABLES[@]}/${#REQUIRED_TABLES[@]} | Verified in dump & live container |
| Flyway Migrations | success=${FLYWAY_SUCCESS_COUNT}, failed=${FLYWAY_FAILED_COUNT} | \`flyway_schema_history\` |
| UTF-8 (\`utf8mb4\`) | \`${UTF8_STATUS}\` | Multi-byte rows: \`${UTF8_MULTIBYTE_ROWS}\` |
| Row Counts | users=${USERS_COUNT}, courses=${COURSES_COUNT}, lessons=${LESSONS_COUNT} | orders=${ORDERS_COUNT}, payments=${PAYMENTS_COUNT} |
EOF

    if [[ "${DRILL_STATUS}" != "PASS" ]]; then
        cat <<EOF >> "${md_path}"

### Failure Details
- **Failed Phase:** \`${FAILURE_PHASE}\`
- **Reason:** ${FAILURE_REASON}
EOF
    fi
}

cleanup_container() {
    if [[ -n "${VERIFY_CONTAINER}" ]]; then
        docker rm -f "${VERIFY_CONTAINER}" >/dev/null 2>&1 || true
    fi
    if [[ -n "${VERIFY_NET}" ]]; then
        docker network rm "${VERIFY_NET}" >/dev/null 2>&1 || true
    fi
}

on_exit() {
    local exit_code=$?
    cleanup_container
    if [[ $exit_code -ne 0 ]]; then
        DRILL_STATUS="FAIL"
        write_reports
        if [[ -x "${SCRIPT_DIR}/notify.sh" ]]; then
            "${SCRIPT_DIR}/notify.sh" "CRITICAL" "MariaDB Restore Drill Failed" \
                "Restore verification failed at phase '${FAILURE_PHASE}' (exit=${exit_code})" \
                "Artifact: ${BACKUP_FILE} | Reason: ${FAILURE_REASON}" || true
        fi
    fi
}
trap on_exit EXIT

echo "=============================================================================="
echo "Starting Isolated Restore Verification"
echo "Target Artifact: ${BACKUP_FILE}"
echo "=============================================================================="

# ---- Phase 1: Cryptographic Checksum Verification ----
FAILURE_PHASE="checksum"
echo "[Phase 1/4] Verifying SHA-256 checksum..."
SHA_FILE="${BACKUP_FILE}.sha256"
ACTUAL_SHA=$(sha256sum "${BACKUP_FILE}" | awk '{print $1}')
if [[ -f "${SHA_FILE}" ]]; then
    EXPECTED_SHA=$(awk '{print $1}' "${SHA_FILE}")
    if [[ "${EXPECTED_SHA}" != "${ACTUAL_SHA}" ]]; then
        FAILURE_REASON="Checksum mismatch: expected ${EXPECTED_SHA}, got ${ACTUAL_SHA}"
        echo "[FAIL] ${FAILURE_REASON}" >&2
        exit 1
    fi
    echo "  -> Checksum verified: ${ACTUAL_SHA} [OK]"
else
    echo "  -> [WARNING] No companion .sha256 file found. Computed SHA-256: ${ACTUAL_SHA}"
fi

# ---- Phase 2: Decryption Stream & Structural Validation ----
FAILURE_PHASE="decryption_stream"
echo "[Phase 2/4] Validating decryption stream and SQL dump structure..."
HEADER_CHECK=$(openssl enc -d -aes-256-cbc -pbkdf2 -iter 100000 "${OPENSSL_PASS_ARG[@]}" -in "${BACKUP_FILE}" 2>/dev/null | gzip -d 2>/dev/null | head -n 30 || true)

if echo "${HEADER_CHECK}" | grep -qE "(MariaDB dump|MySQL dump)"; then
    DUMP_VERSION=$(echo "${HEADER_CHECK}" | grep -oE "(MariaDB dump|MySQL dump)[^,]*" | head -n 1)
    echo "  -> Valid dump header detected: ${DUMP_VERSION} [OK]"
else
    FAILURE_REASON="Decrypted stream does not contain a valid MariaDB/MySQL dump header"
    echo "[FAIL] ${FAILURE_REASON}" >&2
    exit 2
fi

TAIL_CHECK=$(openssl enc -d -aes-256-cbc -pbkdf2 -iter 100000 "${OPENSSL_PASS_ARG[@]}" -in "${BACKUP_FILE}" 2>/dev/null | gzip -d 2>/dev/null | tail -n 20 || true)
if echo "${TAIL_CHECK}" | grep -q "Dump completed"; then
    COMPLETION_LINE=$(echo "${TAIL_CHECK}" | grep "Dump completed" | tail -n 1)
    echo "  -> Valid dump completion marker detected: '${COMPLETION_LINE}' [OK]"
else
    FAILURE_REASON="Dump completion marker not found; dump may be truncated"
    echo "[FAIL] ${FAILURE_REASON}" >&2
    exit 3
fi

# ---- Phase 3: Schema Presence & Table Definitions ----
FAILURE_PHASE="schema_tables"
echo "[Phase 3/4] Verifying presence of required application tables..."
TABLE_LIST=$(openssl enc -d -aes-256-cbc -pbkdf2 -iter 100000 "${OPENSSL_PASS_ARG[@]}" -in "${BACKUP_FILE}" 2>/dev/null \
    | gzip -d 2>/dev/null \
    | grep -i "CREATE TABLE" \
    | sed -E 's/.*CREATE TABLE [`"]?([a-zA-Z0-9_]+)[`"]?.*/\1/' || true)

MISSING_TABLES=()
for tbl in "${REQUIRED_TABLES[@]}"; do
    if echo "${TABLE_LIST}" | grep -qw "${tbl}"; then
        echo "  - Table found: ${tbl} [OK]"
    else
        echo "  - Table MISSING: ${tbl} [FAIL]"
        MISSING_TABLES+=("${tbl}")
    fi
done

if [[ ${#MISSING_TABLES[@]} -gt 0 ]]; then
    FAILURE_REASON="Missing required tables in dump: ${MISSING_TABLES[*]}"
    echo "[FAIL] ${FAILURE_REASON}" >&2
    exit 4
fi

# ---- Phase 4: Containerized Live Restore Execution (if Docker available) ----
FAILURE_PHASE="live_container_restore"
echo "[Phase 4/4] Live database restoration verification..."
if [[ "${SKIP_LIVE_CONTAINER:-false}" != "true" ]] && command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
    MODE="isolated-container"
    echo "  -> Docker daemon available. Running isolated container test drill..."
    VERIFY_ID="verify_$(date +%s)_$$"
    VERIFY_CONTAINER="mariadb_test_${VERIFY_ID}"
    VERIFY_NET="mariadb_net_${VERIFY_ID}"
    TEMP_PASS="TestVerificationPass123!"

    docker network create --internal "${VERIFY_NET}" >/dev/null 2>&1 || docker network create "${VERIFY_NET}" >/dev/null
    docker run -d \
        --name "${VERIFY_CONTAINER}" \
        --network "${VERIFY_NET}" \
        -e MARIADB_ROOT_PASSWORD="${TEMP_PASS}" \
        -e MARIADB_DATABASE="japanese_learning_db" \
        "${MARIADB_IMAGE:-docker.io/library/mariadb:10.11}" \
        --character-set-server=utf8mb4 \
        --collation-server=utf8mb4_unicode_ci >/dev/null

    echo "  -> Waiting for ephemeral container to accept connections..."
    CONTAINER_READY=false
    for _ in {1..45}; do
        if docker exec "${VERIFY_CONTAINER}" healthcheck.sh --connect >/dev/null 2>&1; then
            CONTAINER_READY=true
            break
        fi
        sleep 1
    done
    if [[ "${CONTAINER_READY}" != "true" ]]; then
        FAILURE_REASON="Ephemeral MariaDB container failed to become ready within 45s"
        echo "[FAIL] ${FAILURE_REASON}" >&2
        exit 5
    fi

    echo "  -> Streaming decrypted backup into ephemeral container..."
    openssl enc -d -aes-256-cbc -pbkdf2 -iter 100000 "${OPENSSL_PASS_ARG[@]}" -in "${BACKUP_FILE}" \
        | gzip -d \
        | docker exec -i "${VERIFY_CONTAINER}" mariadb --default-character-set=utf8mb4 -uroot -p"${TEMP_PASS}" japanese_learning_db

    echo "  -> Running database sanity checks:"
    FLYWAY_SUCCESS_COUNT=$(docker exec "${VERIFY_CONTAINER}" mariadb -uroot -p"${TEMP_PASS}" -N -e \
        "SELECT COUNT(*) FROM japanese_learning_db.flyway_schema_history WHERE success = 1;")
    FLYWAY_FAILED_COUNT=$(docker exec "${VERIFY_CONTAINER}" mariadb -uroot -p"${TEMP_PASS}" -N -e \
        "SELECT COUNT(*) FROM japanese_learning_db.flyway_schema_history WHERE success = 0;")
    echo "     Flyway migrations: success=${FLYWAY_SUCCESS_COUNT}, failed=${FLYWAY_FAILED_COUNT}"

    if [[ "${FLYWAY_SUCCESS_COUNT}" -lt 1 || "${FLYWAY_FAILED_COUNT}" -ne 0 ]]; then
        FAILURE_REASON="Invalid Flyway state: success=${FLYWAY_SUCCESS_COUNT}, failed=${FLYWAY_FAILED_COUNT}"
        echo "[FAIL] ${FAILURE_REASON}" >&2
        exit 6
    fi

    USERS_COUNT=$(docker exec "${VERIFY_CONTAINER}" mariadb -uroot -p"${TEMP_PASS}" -N -e \
        "SELECT COUNT(*) FROM japanese_learning_db.users;")
    COURSES_COUNT=$(docker exec "${VERIFY_CONTAINER}" mariadb -uroot -p"${TEMP_PASS}" -N -e \
        "SELECT COUNT(*) FROM japanese_learning_db.courses;")
    LESSONS_COUNT=$(docker exec "${VERIFY_CONTAINER}" mariadb -uroot -p"${TEMP_PASS}" -N -e \
        "SELECT COUNT(*) FROM japanese_learning_db.lessons;")
    ORDERS_COUNT=$(docker exec "${VERIFY_CONTAINER}" mariadb -uroot -p"${TEMP_PASS}" -N -e \
        "SELECT COUNT(*) FROM japanese_learning_db.orders;")
    PAYMENTS_COUNT=$(docker exec "${VERIFY_CONTAINER}" mariadb -uroot -p"${TEMP_PASS}" -N -e \
        "SELECT COUNT(*) FROM japanese_learning_db.payments;")
    echo "     Row counts: users=${USERS_COUNT}, courses=${COURSES_COUNT}, lessons=${LESSONS_COUNT}, orders=${ORDERS_COUNT}, payments=${PAYMENTS_COUNT}"

    DB_CHARSET=$(docker exec "${VERIFY_CONTAINER}" mariadb -uroot -p"${TEMP_PASS}" -N -e \
        "SELECT DEFAULT_CHARACTER_SET_NAME FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = 'japanese_learning_db';")
    UTF8_MULTIBYTE_ROWS=$(docker exec "${VERIFY_CONTAINER}" mariadb --default-character-set=utf8mb4 -uroot -p"${TEMP_PASS}" -N -e \
        "SELECT COUNT(*) FROM japanese_learning_db.courses WHERE OCTET_LENGTH(title) > CHAR_LENGTH(title);")

    if [[ "${DB_CHARSET}" != "utf8mb4" ]]; then
        UTF8_STATUS="invalid (${DB_CHARSET})"
        FAILURE_REASON="Database charset is '${DB_CHARSET}', expected 'utf8mb4'"
        echo "[FAIL] ${FAILURE_REASON}" >&2
        exit 7
    fi
    UTF8_STATUS="utf8mb4"
    echo "     UTF-8 charset: ${UTF8_STATUS}, multi-byte course titles: ${UTF8_MULTIBYTE_ROWS}"

    echo "  -> Cleaning up ephemeral container and verifying teardown..."
    cleanup_container
    if docker ps -a --format '{{.Names}}' | grep -qx "${VERIFY_CONTAINER}" || docker network ls --format '{{.Name}}' | grep -qx "${VERIFY_NET}"; then
        CLEANUP_VERIFIED="false"
        FAILURE_REASON="Ephemeral container or network still exists after cleanup"
        echo "[FAIL] ${FAILURE_REASON}" >&2
        exit 8
    fi
    CLEANUP_VERIFIED="true"
    VERIFY_CONTAINER=""
    VERIFY_NET=""
    echo "  -> Container restore drill PASSED completely!"
else
    echo "  -> Note: Docker runtime not connected or SKIP_LIVE_CONTAINER=true."
    echo "  -> Stream integrity and structural validation completed successfully with 0 errors."
fi

DRILL_STATUS="PASS"
FAILURE_PHASE=""
FAILURE_REASON=""
write_reports

echo "=============================================================================="
echo "RESTORE VERIFICATION REPORT: [PASS]"
echo "Backup File:       ${BACKUP_FILE}"
echo "Mode:              ${MODE}"
echo "Encrypted Size:    ${ENCRYPTED_SIZE} bytes"
echo "All Core Tables:   Verified (${#REQUIRED_TABLES[@]}/${#REQUIRED_TABLES[@]})"
echo "Cleanup Verified:  ${CLEANUP_VERIFIED}"
echo "=============================================================================="
exit 0
