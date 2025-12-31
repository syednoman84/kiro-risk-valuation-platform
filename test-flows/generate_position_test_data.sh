#!/bin/bash

# Position File Upload Test Data Generator
# This script creates sample CSV files and packages them into a ZIP file for testing

set -e

# Configuration
OUTPUT_DIR="${1:-test-flows}"
ZIP_NAME="${2:-position_upload.zip}"
TEMP_DIR=$(mktemp -d)

# Convert to absolute path
if [[ "$OUTPUT_DIR" != /* ]]; then
    OUTPUT_DIR="$(cd "$(dirname "$OUTPUT_DIR")" && pwd)/$(basename "$OUTPUT_DIR")"
fi

echo "Generating position test data..."
echo "Output directory: $OUTPUT_DIR"
echo "ZIP file name: $ZIP_NAME"
echo "Temp directory: $TEMP_DIR"

# Create output directory if it doesn't exist
mkdir -p "$OUTPUT_DIR"

# Create data directory
DATA_DIR="$TEMP_DIR/position_data"
mkdir -p "$DATA_DIR"

# Generate loans.csv
cat > "$DATA_DIR/loans.csv" << 'EOF'
loan_id,current_loan_balance,original_loan_balance,term,maturity_date,interest_rate
LOAN001,250000.00,300000.00,360,2025-12-31,4.5
LOAN002,150000.00,200000.00,240,2026-06-30,5.0
LOAN003,500000.00,600000.00,420,2027-03-31,3.75
LOAN004,320000.00,400000.00,300,2025-09-15,4.25
LOAN005,180000.00,250000.00,180,2026-03-20,5.5
EOF

echo "✓ Created loans.csv"

# Generate payment_schedules.csv
cat > "$DATA_DIR/paymentschedule.csv" << 'EOF'
loan_id,start_date,end_date,interest_rate,frequency,payment_type,num_payments,amount
LOAN001,2023-01-01,2025-12-31,4.5,MONTHLY,PRINCIPAL_AND_INTEREST,360,1520.06
LOAN002,2023-06-01,2026-06-30,5.0,MONTHLY,PRINCIPAL_AND_INTEREST,240,930.51
LOAN003,2023-03-01,2027-03-31,3.75,MONTHLY,PRINCIPAL_AND_INTEREST,420,2839.33
LOAN004,2023-09-15,2025-09-15,4.25,MONTHLY,PRINCIPAL_AND_INTEREST,300,1850.75
LOAN005,2024-03-20,2026-03-20,5.5,MONTHLY,PRINCIPAL_AND_INTEREST,180,1125.42
EOF

echo "✓ Created paymentschedule.csv"

# Generate rate_schedules.csv
cat > "$DATA_DIR/rateschedule.csv" << 'EOF'
loan_id,term,initial_fixed_rate_period,initial_interest_rate,index,margin,rate_cap,adjustment_frequency
LOAN001,360,60,4.5,SOFR,2.0,7.5,ANNUAL
LOAN002,240,48,5.0,PRIME,1.5,8.0,ANNUAL
LOAN003,420,84,3.75,LIBOR,2.5,6.5,SEMI_ANNUAL
LOAN004,300,72,4.25,SOFR,1.75,7.0,ANNUAL
LOAN005,180,36,5.5,PRIME,2.0,8.5,ANNUAL
EOF

echo "✓ Created rateschedule.csv"

# Generate custom_fields.csv (optional)
cat > "$DATA_DIR/customfields.csv" << 'EOF'
loan_id,field_name,field_value
LOAN001,property_type,RESIDENTIAL
LOAN001,loan_purpose,PURCHASE
LOAN002,property_type,COMMERCIAL
LOAN002,loan_purpose,REFINANCE
LOAN003,property_type,MULTIFAMILY
LOAN003,loan_purpose,PURCHASE
LOAN004,property_type,RESIDENTIAL
LOAN004,loan_purpose,CASH_OUT_REFI
LOAN005,property_type,COMMERCIAL
LOAN005,loan_purpose,BRIDGE
EOF

echo "✓ Created custom_fields.csv"

# Create ZIP file
cd "$TEMP_DIR"
zip -r "$ZIP_NAME" position_data/ > /dev/null 2>&1

# Move ZIP to output directory
mv "$TEMP_DIR/$ZIP_NAME" "$OUTPUT_DIR/$ZIP_NAME"

# Cleanup
rm -rf "$TEMP_DIR"

echo ""
echo "✓ Successfully created $OUTPUT_DIR/$ZIP_NAME"
echo ""

# Verify file exists before trying to list contents
if [ -f "$OUTPUT_DIR/$ZIP_NAME" ]; then
    echo "ZIP file contents:"
    unzip -l "$OUTPUT_DIR/$ZIP_NAME"
else
    echo "Warning: ZIP file not found at $OUTPUT_DIR/$ZIP_NAME"
fi
echo ""
echo "Test data generation complete!"
echo ""
echo "Next steps:"
echo "1. Update Postman environment variables:"
echo "   - keycloak_host: localhost"
echo "   - keycloak_port: 8180"
echo "   - keycloak_client_secret: <your-client-secret>"
echo "   - analyst_username: <analyst-username>"
echo "   - analyst_password: <analyst-password>"
echo "   - position_service_host: localhost"
echo "   - position_service_port: 8080"
echo "   - tenant_id: <your-tenant-id>"
echo "   - position_file_path: $OUTPUT_DIR/$ZIP_NAME"
echo ""
echo "2. Run Postman collection: Position_File_Upload_Testing.postman_collection.json"
echo "3. Start with '1. Get Access Token' request"
echo "4. Follow with '2. Upload Position File' request"
echo "5. Monitor progress with '3. Check Upload Progress' request"
