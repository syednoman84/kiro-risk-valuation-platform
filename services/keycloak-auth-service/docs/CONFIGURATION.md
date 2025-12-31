# Keycloak Configuration Guide

## Overview

This guide provides detailed information about configuring Keycloak for the Risk Valuation Platform, including realm settings, client configuration, and role management.

## Realm Configuration

### Accessing Realm Settings

1. Log in to the Keycloak admin console: `http://localhost:8180/admin`
2. Select the `risk-valuation` realm from the dropdown
3. Click on "Realm Settings" in the left sidebar

### Key Realm Settings

#### General

- **Realm Name**: `risk-valuation`
- **Display Name**: Risk Valuation Platform
- **Enabled**: Yes
- **User-Managed Access**: No

#### Tokens

- **Access Token Lifespan**: 300 seconds (5 minutes)
- **Access Token Lifespan For Implicit Flow**: 900 seconds (15 minutes)
- **Refresh Token Max Reuse**: 0 (unlimited)
- **Offline Session Idle Timeout**: 2592000 seconds (30 days)
- **Offline Session Max Lifespan**: 5184000 seconds (60 days)

#### Events

- **Events Enabled**: Yes
- **Admin Events Enabled**: Yes
- **Admin Events Details Enabled**: Yes
- **Events Listeners**: jboss-logging

## Client Configuration

### Service Account Clients

Service account clients are used for service-to-service communication using the Client Credentials flow.

#### Creating a Service Account Client

1. Go to **Clients** in the left sidebar
2. Click **Create**
3. Enter the client ID (e.g., `position-service`)
4. Click **Save**

#### Configuring Service Account Client

1. Go to the **Settings** tab
2. Set the following:
   - **Client Protocol**: openid-connect
   - **Access Type**: confidential
   - **Standard Flow Enabled**: OFF
   - **Implicit Flow Enabled**: OFF
   - **Direct Access Grants Enabled**: OFF
   - **Service Accounts Enabled**: ON
   - **Authorization Enabled**: OFF

3. Go to the **Credentials** tab
4. Copy the **Client Secret** (e.g., `position-service-secret`)

5. Go to the **Mappers** tab
6. Click **Create**
7. Configure the mapper:
   - **Name**: service_name
   - **Mapper Type**: Hardcoded claim
   - **Token Claim Name**: service_name
   - **Claim Value**: position-service
   - **Add to ID token**: ON
   - **Add to access token**: ON
   - **Add to userinfo**: ON

### Frontend Client

The frontend client is used for user authentication using the Authorization Code flow.

#### Creating a Frontend Client

1. Go to **Clients** in the left sidebar
2. Click **Create**
3. Enter the client ID: `risk-valuation-frontend`
4. Click **Save**

#### Configuring Frontend Client

1. Go to the **Settings** tab
2. Set the following:
   - **Client Protocol**: openid-connect
   - **Access Type**: public
   - **Standard Flow Enabled**: ON
   - **Implicit Flow Enabled**: OFF
   - **Direct Access Grants Enabled**: ON
   - **Service Accounts Enabled**: OFF
   - **Authorization Enabled**: OFF

3. Set **Valid Redirect URIs**:
   - `http://localhost:3000/*`
   - `http://localhost:3000/callback`

4. Set **Web Origins**:
   - `http://localhost:3000`

5. Go to the **Mappers** tab
6. Create mappers for tenant_id and roles:

**Mapper 1: tenant_id**
- **Name**: tenant_id
- **Mapper Type**: User Attribute
- **User Attribute**: tenant_id
- **Token Claim Name**: tenant_id
- **Add to ID token**: ON
- **Add to access token**: ON
- **Add to userinfo**: ON

**Mapper 2: roles**
- **Name**: roles
- **Mapper Type**: User Realm Role
- **Token Claim Name**: roles
- **Add to ID token**: ON
- **Add to access token**: ON
- **Add to userinfo**: ON
- **Multivalued**: ON

## Role Management

### Creating Roles

1. Go to **Roles** in the left sidebar
2. Click **Create**
3. Enter the role name (e.g., `admin`)
4. Enter a description
5. Click **Save**

### Default Roles

The following roles are created by default:

| Role | Description | Permissions |
|------|-------------|-------------|
| admin | Full platform access, user management | All operations |
| analyst | Can create and run models | Create models, execute models, view results |
| viewer | Read-only access to results | View results only |

### Assigning Roles to Users

1. Go to **Users** in the left sidebar
2. Click on the user
3. Go to the **Role Mappings** tab
4. Select roles from the **Available Roles** list
5. Click **Add selected**

## User Management

### Creating Users

1. Go to **Users** in the left sidebar
2. Click **Add user**
3. Enter the username
4. Set **Email Verified**: ON (for testing)
5. Click **Save**

### Setting User Password

1. Go to the user's **Credentials** tab
2. Click **Set Password**
3. Enter the password
4. Set **Temporary**: OFF (for testing)
5. Click **Set Password**

### Assigning Tenant to User

1. Go to the user's **Attributes** tab
2. Click **Add**
3. Enter:
   - **Key**: tenant_id
   - **Value**: ABC (or appropriate tenant code)
4. Click **Add**

### Assigning Roles to User

1. Go to the user's **Role Mappings** tab
2. Select roles from the **Available Roles** list
3. Click **Add selected**

## Token Claims Configuration

### User Token Claims

The following claims are included in user tokens:

```json
{
  "sub": "user-uuid",
  "preferred_username": "username",
  "email": "user@example.com",
  "tenant_id": "ABC",
  "roles": ["analyst", "viewer"],
  "iat": 1234567890,
  "exp": 1234571490,
  "iss": "http://localhost:8180/realms/risk-valuation",
  "aud": "risk-valuation-frontend"
}
```

### Service Token Claims

The following claims are included in service tokens:

```json
{
  "sub": "service-account-position-service",
  "service_name": "position-service",
  "client_id": "position-service",
  "iat": 1234567890,
  "exp": 1234571490,
  "iss": "http://localhost:8180/realms/risk-valuation",
  "aud": "position-service"
}
```

## Configuring Token Mappers

### Adding Custom Claims

1. Go to **Clients** and select the client
2. Go to the **Mappers** tab
3. Click **Create**
4. Select the mapper type:
   - **User Attribute**: Map user attributes to token claims
   - **Hardcoded claim**: Add a fixed value to token claims
   - **User Realm Role**: Map realm roles to token claims
   - **User Client Role**: Map client roles to token claims

### Example: Adding tenant_id Claim

1. **Name**: tenant_id
2. **Mapper Type**: User Attribute
3. **User Attribute**: tenant_id
4. **Token Claim Name**: tenant_id
5. **Add to ID token**: ON
6. **Add to access token**: ON
7. **Add to userinfo**: ON

## Configuring Scopes

### Default Scopes

The following scopes are available:

- `openid`: Required for OpenID Connect
- `profile`: Includes user profile information
- `email`: Includes user email

### Adding Custom Scopes

1. Go to **Client Scopes** in the left sidebar
2. Click **Create**
3. Enter the scope name
4. Click **Save**

## Configuring Protocol Mappers

### Built-in Mappers

Keycloak provides several built-in mappers:

- **User Attribute**: Maps user attributes to token claims
- **Hardcoded claim**: Adds a fixed value to token claims
- **User Realm Role**: Maps realm roles to token claims
- **User Client Role**: Maps client roles to token claims
- **Group Membership**: Maps group membership to token claims

### Creating Custom Mappers

1. Go to **Client Scopes** or **Clients**
2. Go to the **Mappers** tab
3. Click **Create**
4. Select the mapper type
5. Configure the mapper settings
6. Click **Save**

## Configuring Authentication Flows

### Default Authentication Flow

The default authentication flow includes:

1. **Cookie**: Check if user has an existing session
2. **Kerberos**: Attempt Kerberos authentication (if configured)
3. **Forms**: Display login form

### Customizing Authentication Flow

1. Go to **Authentication** in the left sidebar
2. Select the flow to customize
3. Click **Edit** to modify the flow
4. Add or remove authenticators as needed

## Configuring Identity Providers

### Adding External Identity Providers

1. Go to **Identity Providers** in the left sidebar
2. Click **Add provider**
3. Select the provider type (e.g., Google, GitHub, SAML)
4. Configure the provider settings
5. Click **Save**

## Configuring User Federation

### Adding LDAP User Federation

1. Go to **User Federation** in the left sidebar
2. Click **Add provider**
3. Select **ldap**
4. Configure LDAP settings:
   - **Console Display Name**: LDAP
   - **Edit Mode**: READ_ONLY or WRITABLE
   - **Sync Registrations**: ON or OFF
   - **Vendor**: Active Directory, Red Hat Directory Server, etc.
   - **Connection URL**: ldap://ldap-server:389
   - **Users DN**: ou=users,dc=example,dc=com
   - **Bind DN**: cn=admin,dc=example,dc=com
   - **Bind Credential**: password
5. Click **Save**

## Monitoring and Troubleshooting

### Viewing Events

1. Go to **Events** in the left sidebar
2. View recent events
3. Filter by event type, user, or date range

### Viewing Admin Events

1. Go to **Admin Events** in the left sidebar
2. View recent admin events
3. Filter by operation, resource type, or date range

### Checking Token Validity

Use an online JWT decoder or the following command:

```bash
TOKEN="eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9..."
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq .
```

### Verifying Token Signature

1. Get the realm's public key:
```bash
curl http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs
```

2. Verify the token signature using the public key

## Best Practices

1. **Use HTTPS in Production**: Always use HTTPS for Keycloak in production
2. **Rotate Secrets**: Regularly rotate client secrets
3. **Monitor Events**: Monitor authentication and admin events for anomalies
4. **Implement Rate Limiting**: Limit token requests to prevent abuse
5. **Use Strong Passwords**: Enforce strong password policies
6. **Enable MFA**: Enable multi-factor authentication for admin users
7. **Backup Configuration**: Regularly export realm configuration
8. **Update Keycloak**: Keep Keycloak updated with security patches
