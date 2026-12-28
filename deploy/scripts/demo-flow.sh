#!/usr/bin/env bash
# Runs the whole story through the gateway: publish a course, enroll, study, take the test, finish.
# Needs jq. It adds demo data, so do not run it against a system with real students.
set -euo pipefail
# shellcheck source=lib.sh
source "$(dirname "$0")/lib.sh"

run_id=$(date +%s)
correlation_id="demo-$run_id"
instructor=$(token_for instructor1)
other_instructor=$(token_for instructor2)
student=$(token_for student1)

# call <token> <method> <path> [json] [extra curl options]: prints the body, stops on an error status
call() {
  local token=$1 method=$2 path=$3 body=${4:-} response status
  shift $(($# < 4 ? $# : 4))
  response=$(curl -sS --max-time 30 -w '\n%{http_code}' -X "$method" "$GATEWAY_URL/api/v1$path" \
    -H "Authorization: Bearer $token" -H "X-Correlation-Id: $correlation_id" \
    -H 'Content-Type: application/json' ${body:+--data "$body"} "$@")
  status=${response##*$'\n'}
  response=${response%$'\n'*}
  if ((status >= 400)); then
    echo "$method $path -> $status: $response" >&2
    return 1
  fi
  printf '%s' "$response"
}

step() { printf '\n== %s\n' "$1"; }

# A rejected call is part of the story, so an accepted one is the failure.
refused() {
  if call "$@" > /dev/null; then
    echo "This call should have been refused" >&2
    return 1
  fi
}

# Messages between services take a moment, so ask again for up to 30 seconds.
wait_for() {
  local filter=$1 result
  shift
  for _ in $(seq 30); do
    result=$(call "$@" 2> /dev/null) || result=null
    if jq -e "$filter" <<< "$result" > /dev/null; then
      jq -c "$filter" <<< "$result"
      return
    fi
    sleep 1
  done
  echo "Gave up waiting for: $filter" >&2
  return 1
}

question() {
  jq -nc --arg content "$1" --arg right "$2" --arg wrong "$3" --argjson order "$4" \
    '{content: $content, sortOrder: $order,
      options: [{content: $right, correct: true}, {content: $wrong, correct: false}]}'
}

step "Instructor 1 writes a course with two lessons and publishes it"
course=$(call "$instructor" POST /courses \
  "{\"title\":\"Java căn bản $run_id\",\"description\":\"Học Java từ đầu\"}" | jq -r .data.id)
chapter=$(call "$instructor" POST "/courses/$course/chapters" \
  '{"title":"Chương 1: Làm quen","sortOrder":1}' | jq -r .data.id)
lesson_1=$(call "$instructor" POST "/chapters/$chapter/lessons" \
  '{"title":"Cài đặt JDK","content":"Tải JDK 25 và cài đặt.","sortOrder":1}' | jq -r .data.id)
lesson_2=$(call "$instructor" POST "/chapters/$chapter/lessons" \
  '{"title":"Chương trình đầu tiên","content":"Viết Hello World.","sortOrder":2}' | jq -r .data.id)
call "$instructor" POST "/courses/$course/publish" | jq -c '.data | {id, status}'

step "The test of the course has two questions; both must be right"
assessment=$(call "$instructor" POST /assessments \
  "{\"courseId\":\"$course\",\"title\":\"Kiểm tra cuối khóa\",\"passScore\":100,\"maxAttempts\":3}" |
  jq -r .data.id)
question_1=$(call "$instructor" POST "/assessments/$assessment/questions" \
  "$(question 'JVM là viết tắt của gì?' 'Java Virtual Machine' 'Java Vendor Machine' 1)")
question_2=$(call "$instructor" POST "/assessments/$assessment/questions" \
  "$(question 'Lệnh nào biên dịch mã Java?' 'javac' 'java' 2)")
call "$instructor" POST "/assessments/$assessment/publish" | jq -c '.data | {id, status}'

step "Instructor 2 cannot change this course, and a student cannot create one"
refused "$other_instructor" POST "/courses/$course/archive"
refused "$student" POST /courses '{"title":"Khóa của học viên"}'

step "Student 1 enrolls; a second enrollment is refused"
call "$student" GET /users/me | jq -c '.data | {fullName, role}'
enrollment=$(call "$student" POST /enrollments "{\"courseId\":\"$course\"}" | jq -r .data.id)
call "$student" GET "/enrollments/$enrollment" | jq -c '.data | {courseTitle, status}'
refused "$student" POST /enrollments "{\"courseId\":\"$course\"}"

step "Student 1 finishes both lessons"
wait_for '.data | select(.totalLessons == 2) | {percent}' "$student" GET "/course-progress/$enrollment"
for lesson in "$lesson_1" "$lesson_2"; do
  call "$student" POST "/course-progress/$enrollment/complete-lesson" "{\"lessonId\":\"$lesson\"}" |
    jq -c '.data | {completedLessons, totalLessons, percent}'
done

# answers <index of the option chosen for question 2>: question 1 is always right
answers() {
  jq -nc --argjson first "$question_1" --argjson second "$question_2" --argjson option "$1" \
    '{answers: [
      {questionId: $first.data.id, optionId: $first.data.options[0].id},
      {questionId: $second.data.id, optionId: $second.data.options[$option].id}]}'
}

step "First attempt fails; sending the same request twice uses one attempt only"
wait_for '.data | {title, maxAttempts}' "$student" GET "/assessments/$assessment"
for _ in 1 2; do
  call "$student" POST "/assessments/$assessment/attempts" "$(answers 1)" \
    -H "Idempotency-Key: $run_id-1" | jq -c '.data | {attemptNumber, score, passed}'
done

step "Second attempt passes, so the course is completed"
call "$student" POST "/assessments/$assessment/attempts" "$(answers 0)" \
  -H "Idempotency-Key: $run_id-2" | jq -c '.data | {attemptNumber, score, passed}'
wait_for '.data | select(.status == "COMPLETED") | {status, completedAt}' \
  "$student" GET "/enrollments/$enrollment"

step "Student 1 was told about every step"
wait_for "[.data[] | select(.courseId == \"$course\") | .message] | select(length == 4)" \
  "$student" GET "/notifications?size=20"

printf '\nDone. Search in Kibana for correlationId: "%s"\n' "$correlation_id"
