#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
TIMEOUT_SECONDS="${TIMEOUT_SECONDS:-90}"

orders=(
  "NT-100101 NOVA-M 0888100001 ACTIVE"
  "NT-100102 NOVA-S 0888100002 ACTIVE"
  "NT-100109 NOVA-XL 0888100003 REJECTED"
  "NT-100119 NOVA-L 0888100004 REJECTED"
  "NT-100103 NOVA-L 0899100005 REFUNDED"
  "NT-100104 NOVA-M 0899100006 REFUNDED"
  "NT-100105 NOVA-XL 0888100007 ACTIVE"
  "NT-100106 NOVA-S 0888100008 ACTIVE"
  "NT-100129 NOVA-S 0888100009 ACTIVE"
  "NT-100107 NOVA-M 0888100010 ACTIVE"
)

json_field() {
  sed -n "s/.*\"$1\":\"\([^\"]*\)\".*/\1/p" | head -n 1
}

order_ids=()
expected=()
labels=()

echo "Waiting for ${BASE_URL} to accept requests"
ready_deadline=$((SECONDS + TIMEOUT_SECONDS))
until curl -sf "${BASE_URL}/api/v1/plans" > /dev/null; do
  if [[ ${SECONDS} -ge ${ready_deadline} ]]; then
    echo "${BASE_URL} did not answer within ${TIMEOUT_SECONDS}s" >&2
    exit 1
  fi
  sleep 2
done

echo "Placing ${#orders[@]} orders through ${BASE_URL}"
for order in "${orders[@]}"; do
  read -r customer plan phone outcome <<< "${order}"
  body=$(printf '{"customerId":"%s","planCode":"%s","phoneNumber":"%s"}' "${customer}" "${plan}" "${phone}")
  response=$(curl -sS --fail-with-body -X POST "${BASE_URL}/api/v1/orders" \
    -H "Content-Type: application/json" \
    -H "X-Correlation-Id: demo-${customer}" \
    -d "${body}")
  order_id=$(json_field orderId <<< "${response}")
  order_ids+=("${order_id}")
  expected+=("${outcome}")
  labels+=("${customer} ${plan} ${phone}")
  echo "  ${order_id}  ${customer} ${plan} ${phone}"
done

is_final() {
  [[ "$1" == "ACTIVE" || "$1" == "REJECTED" || "$1" == "REFUNDED" ]]
}

echo
echo "Waiting for the saga to finish"
deadline=$((SECONDS + TIMEOUT_SECONDS))
statuses=()
while true; do
  statuses=()
  pending=0
  for order_id in "${order_ids[@]}"; do
    status=$(curl -sf "${BASE_URL}/api/v1/orders/${order_id}" | json_field status)
    statuses+=("${status}")
    is_final "${status}" || pending=$((pending + 1))
  done
  if [[ ${pending} -eq 0 || ${SECONDS} -ge ${deadline} ]]; then
    break
  fi
  sleep 2
done

echo
printf "%-38s %-32s %-10s %s\n" "ORDER" "CUSTOMER / PLAN / PHONE" "STATUS" "EXPECTED"
unfinished=0
for i in "${!order_ids[@]}"; do
  note="${expected[$i]}"
  if [[ "${expected[$i]}" == "ACTIVE" ]]; then
    note="ACTIVE (REFUNDED if the simulated network times out)"
  fi
  printf "%-38s %-32s %-10s %s\n" "${order_ids[$i]}" "${labels[$i]}" "${statuses[$i]}" "${note}"
  is_final "${statuses[$i]}" || unfinished=$((unfinished + 1))
done

if [[ ${unfinished} -gt 0 ]]; then
  echo
  echo "${unfinished} order(s) did not reach a final status within ${TIMEOUT_SECONDS}s" >&2
  exit 1
fi
