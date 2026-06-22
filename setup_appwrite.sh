#!/bin/bash
# =============================================================
# سكريبت إنشاء قاعدة البيانات والجداول في Appwrite
# شغّله مرة واحدة فقط بعد إنشاء الـ Project
# =============================================================

PROJECT="690734a20027ecaee086"
KEY="standard_6e4e94b4cb3488035429f00567138933fe1bde7644dfa236c6231091561a0e6874659753cd6f6c75ec302a9a36d24f0cf0579f0d043b117fb2cdadb0fb10e53457e56d0016ca01063fa1ec6894f4d61385a0042c8d51ebf4ad813b4d8fd49ddd446334a611ba3e0f10f6fc5f7fb62ee454d6277020968bb850a2d7b763d605b2"
BASE="https://fra.cloud.appwrite.io/v1"
DB="eashebrew_db"

H_JSON="Content-Type: application/json"
H_PROJ="X-Appwrite-Project: $PROJECT"
H_KEY="X-Appwrite-Key: $KEY"

ok()  { echo "✓ $1"; }
err() { echo "✗ $1: $2"; }

run() {
  local label="$1"; shift
  local res=$(curl -s "$@")
  local code=$(echo "$res" | python3 -c "import sys,json; d=json.load(sys.stdin); print(d.get('code','ok'))" 2>/dev/null)
  if [[ "$code" == "ok" || -z "$code" ]]; then
    ok "$label"
  else
    err "$label" "$(echo "$res" | python3 -c "import sys,json; print(json.load(sys.stdin).get('message',''))" 2>/dev/null)"
  fi
}

attr() {
  local db="$1" col="$2" key="$3" type="$4" required="$5"
  run "  attr: $key ($type)" \
    -X POST "$BASE/databases/$db/collections/$col/attributes/$type" \
    -H "$H_JSON" -H "$H_PROJ" -H "$H_KEY" \
    -d "{\"key\":\"$key\",\"required\":$required}"
}

attr_bool() {
  local db="$1" col="$2" key="$3" required="$4"
  run "  attr: $key (boolean)" \
    -X POST "$BASE/databases/$db/collections/$col/attributes/boolean" \
    -H "$H_JSON" -H "$H_PROJ" -H "$H_KEY" \
    -d "{\"key\":\"$key\",\"required\":$required}"
}

attr_int() {
  local db="$1" col="$2" key="$3" required="$4"
  run "  attr: $key (integer)" \
    -X POST "$BASE/databases/$db/collections/$col/attributes/integer" \
    -H "$H_JSON" -H "$H_PROJ" -H "$H_KEY" \
    -d "{\"key\":\"$key\",\"required\":$required}"
}

# ─────────────────────────────────────────
# 1. إنشاء قاعدة البيانات
# ─────────────────────────────────────────
echo ""
echo "=== إنشاء قاعدة البيانات ==="
run "database: $DB" \
  -X POST "$BASE/databases" \
  -H "$H_JSON" -H "$H_PROJ" -H "$H_KEY" \
  -d "{\"databaseId\":\"$DB\",\"name\":\"EasHebrew Database\"}"

sleep 1

# ─────────────────────────────────────────
# 2. teachers
# ─────────────────────────────────────────
echo ""
echo "=== جدول: teachers ==="
run "collection: teachers" \
  -X POST "$BASE/databases/$DB/collections" \
  -H "$H_JSON" -H "$H_PROJ" -H "$H_KEY" \
  -d '{"collectionId":"teachers","name":"Teachers","documentSecurity":false,"permissions":["read(\"any\")","create(\"any\")","update(\"any\")"]}'
sleep 1
attr  "$DB" teachers authUserId  string  true
attr  "$DB" teachers displayName string  true
attr  "$DB" teachers email        string  true
attr  "$DB" teachers createdAt    string  false

# ─────────────────────────────────────────
# 3. class_codes
# ─────────────────────────────────────────
echo ""
echo "=== جدول: class_codes ==="
run "collection: class_codes" \
  -X POST "$BASE/databases/$DB/collections" \
  -H "$H_JSON" -H "$H_PROJ" -H "$H_KEY" \
  -d '{"collectionId":"class_codes","name":"Class Codes","documentSecurity":false,"permissions":["read(\"any\")","create(\"any\")","update(\"any\")"]}'
sleep 1
attr      "$DB" class_codes teacherId  string  true
attr      "$DB" class_codes label       string  true
attr_bool "$DB" class_codes active              true
attr      "$DB" class_codes createdAt   string  false

# ─────────────────────────────────────────
# 4. students
# ─────────────────────────────────────────
echo ""
echo "=== جدول: students ==="
run "collection: students" \
  -X POST "$BASE/databases/$DB/collections" \
  -H "$H_JSON" -H "$H_PROJ" -H "$H_KEY" \
  -d '{"collectionId":"students","name":"Students","documentSecurity":false,"permissions":["read(\"any\")","create(\"any\")","update(\"any\")"]}'
sleep 1
attr      "$DB" students displayName   string  true
attr      "$DB" students classCodeId   string  true
attr      "$DB" students teacherId     string  true
attr_int  "$DB" students totalSessions         false
attr      "$DB" students firstSeenAt   string  false
attr      "$DB" students lastSeenAt    string  false

# ─────────────────────────────────────────
# 5. lesson_results
# ─────────────────────────────────────────
echo ""
echo "=== جدول: lesson_results ==="
run "collection: lesson_results" \
  -X POST "$BASE/databases/$DB/collections" \
  -H "$H_JSON" -H "$H_PROJ" -H "$H_KEY" \
  -d '{"collectionId":"lesson_results","name":"Lesson Results","documentSecurity":false,"permissions":["read(\"any\")","create(\"any\")"]}'
sleep 1
attr      "$DB" lesson_results studentName   string  true
attr      "$DB" lesson_results classCodeId   string  true
attr      "$DB" lesson_results teacherId     string  true
attr      "$DB" lesson_results mode           string  true
attr_int  "$DB" lesson_results level                 true
attr_int  "$DB" lesson_results correctCount          true
attr_int  "$DB" lesson_results totalCount            true
attr      "$DB" lesson_results completedAt   string  false

echo ""
echo "=== اكتمل الإعداد ==="
