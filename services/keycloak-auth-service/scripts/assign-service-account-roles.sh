#!/bin/bash

# Assign Realm Roles to Service Accounts
# This script assigns realm roles to service account users in Keycloak
# It runs after the realm is imported to set up proper authorization

set -e

KEYCLOAK_URL="${KEYCLOAK_URL:-http://localhost:8180}"
ADMIN_USER="${ADMIN_USER:-admin}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-admin_password}"
REALM="${REALM:-risk-valuation}"

echo "=========================================="
echo "Assigning Service Account Roles"
echo "=========================================="
echo "Keycloak URL: $KEYCLOAK_URL"
echo "Realm: $REALM"
echo ""

# Wait for Keycloak to be ready
echo "Waiting for Keycloak to be ready..."
for i in {1..30}; do
  if curl -s "$KEYCLOAK_URL/admin" > /dev/null 2>&1; then
    echo "✓ Keycloak is ready!"
    break
  fi
  echo "  Attempt $i/30: Waiting for Keycloak..."
  sleep 2
done

# Get admin token
echo ""
echo "Authenticating with Keycloak..."
ADMIN_TOKEN=$(curl -s -X POST "$KEYCLOAK_URL/realms/master/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=admin-cli" \
  -d "username=$ADMIN_USER" \
  -d "password=$ADMIN_PASSWORD" \
  -d "grant_type=password" | jq -r '.access_token')

if [ -z "$ADMIN_TOKEN" ] || [ "$ADMIN_TOKEN" == "null" ]; then
  echo "✗ Failed to get admin token"
  exit 1
fi

echo "✓ Admin token obtained successfully"

# Function to get role ID
get_role_id() {
  local role_name=$1
  local token=$2
  
  curl -s -X GET "$KEYCLOAK_URL/admin/realms/$REALM/roles/$role_name" \
    -H "Authorization: Bearer $token" | jq -r '.id'
}

# Function to get service account user ID
get_service_account_user_id() {
  local client_id=$1
  local token=$2
  
  curl -s -X GET "$KEYCLOAK_URL/admin/realms/$REALM/clients/$client_id/service-account-user" \
    -H "Authorization: Bearer $token" | jq -r '.id'
}

# Function to get client ID by client ID string
get_client_id() {
  local client_id_str=$1
  local token=$2
  
  curl -s -X GET "$KEYCLOAK_URL/admin/realms/$REALM/clients?clientId=$client_id_str" \
    -H "Authorization: Bearer $token" | jq -r '.[0].id'
}

# Function to assign realm role to user
assign_realm_role_to_user() {
  local user_id=$1
  local role_id=$2
  local role_name=$3
  local token=$4
  
  echo "  Assigning role '$role_name' to user..."
  
  RESPONSE=$(curl -s -w "\n%{http_code}" -X POST \
    "$KEYCLOAK_URL/admin/realms/$REALM/users/$user_id/role-mappings/realm" \
    -H "Authorization: Bearer $token" \
    -H "Content-Type: application/json" \
    -d '[{
      "id": "'$role_id'",
      "name": "'$role_name'"
    }]')
  
  HTTP_CODE=$(echo "$RESPONSE" | tail -n1)
  
  if [ "$HTTP_CODE" == "204" ] || [ "$HTTP_CODE" == "200" ]; then
    echo "  ✓ Role '$role_name' assigned successfully"
    return 0
  elif [ "$HTTP_CODE" == "409" ]; then
    echo "  ⚠ Role '$role_name' already assigned"
    return 0
  else
    echo "  ✗ Failed to assign role '$role_name' (HTTP $HTTP_CODE)"
    return 1
  fi
}

# Get tenant-admin role ID
echo ""
echo "Getting tenant_admin role ID..."
TENANT_ADMIN_ROLE_ID=$(get_role_id "tenant_admin" "$ADMIN_TOKEN")

if [ -z "$TENANT_ADMIN_ROLE_ID" ] || [ "$TENANT_ADMIN_ROLE_ID" == "null" ]; then
  echo "✗ Failed to get tenant_admin role ID"
  exit 1
fi

echo "✓ tenant_admin role ID: $TENANT_ADMIN_ROLE_ID"

# Assign tenant_admin role to tenant-management-service service account
echo ""
echo "Processing tenant-management-service service account..."

TENANT_MGMT_CLIENT_ID=$(get_client_id "tenant-management-service" "$ADMIN_TOKEN")

if [ -z "$TENANT_MGMT_CLIENT_ID" ] || [ "$TENANT_MGMT_CLIENT_ID" == "null" ]; then
  echo "✗ Failed to get tenant-management-service client ID"
  exit 1
fi

echo "✓ tenant-management-service client ID: $TENANT_MGMT_CLIENT_ID"

TENANT_MGMT_USER_ID=$(get_service_account_user_id "$TENANT_MGMT_CLIENT_ID" "$ADMIN_TOKEN")

if [ -z "$TENANT_MGMT_USER_ID" ] || [ "$TENANT_MGMT_USER_ID" == "null" ]; then
  echo "✗ Failed to get tenant-management-service service account user ID"
  exit 1
fi

echo "✓ tenant-management-service service account user ID: $TENANT_MGMT_USER_ID"

assign_realm_role_to_user "$TENANT_MGMT_USER_ID" "$TENANT_ADMIN_ROLE_ID" "tenant_admin" "$ADMIN_TOKEN"

# Display summary
echo ""
echo "=========================================="
echo "Service Account Role Assignment Complete"
echo "=========================================="
echo "✓ tenant-management-service → tenant_admin role"
echo ""
echo "Service accounts can now authenticate and use their assigned roles."
echo "=========================================="

