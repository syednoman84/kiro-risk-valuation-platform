# Requirements Document: Position Management Service

## Introduction

The Position Management Service is a microservice responsible for managing loan position files within the Risk Valuation Platform. It handles the complete lifecycle of position files including upload, validation, parsing, storage, retrieval, and deletion. Position files are ZIP archives containing multiple CSV files (loans.csv, paymentschedule.csv, customfields.csv, rateschedule.csv) that represent loan portfolio data. This service provides REST APIs for all CRUD operations and ensures data integrity through comprehensive validation.

## Glossary

- **Position File**: A ZIP archive containing multiple CSV files representing loan portfolio data
- **loans.csv**: CSV file containing core loan information (loan ID, borrower, principal, rate, term, etc.)
- **paymentschedule.csv**: CSV file containing scheduled payment information for loans
- **customfields.csv**: CSV file containing custom fields specific to the portfolio
- **rateschedule.csv**: CSV file containing interest rate schedule information
- **Position Metadata**: Information about a position file including name, upload timestamp, file size, loan count, and validation status
- **CSV Parsing**: The process of reading and validating CSV file structure and content
- **Data Extraction**: The process of reading loan data from parsed CSV files into structured format
- **Position Storage**: Persistent storage of position file data and metadata
- **Position Retrieval**: Fetching position file data and metadata from storage
- **Validation Error**: An error encountered during position file validation or parsing

## Requirements

### Requirement 1: Position File Upload and Validation

**User Story:** As a financial analyst, I want to upload position files and have them validated, so that I can ensure data quality before using them in valuations.

#### Acceptance Criteria

1. WHEN a user uploads a file THEN the system SHALL validate that the file is a ZIP archive and reject non-ZIP files with a clear error message
2. WHEN a ZIP file is uploaded THEN the system SHALL validate that it contains all required CSV files (loans.csv, paymentschedule.csv, customfields.csv, rateschedule.csv) and reject the upload process if any of these csv files is missing.
3. WHEN a position file is uploaded THEN the system should check that loan.csv has columns for LOANID, POSITIONDATE, CURRENTLOANBALANCE, ORIGINALLOANBALANCE, TERM, MATURITYDATE, INTERESTRATE otherwise system should not upload anything and let the user know with clear message that upload is failed due to missing required columns.
4. WHEN a position file is uploaded THEN the system should check that paymentschedule.csv has columns for LOANID, POSITIONDATE, STARTDATE, ENDDATE, INTERESTRATE, FREQUENCY, PAYMENTTYPE, NUMPAYMENTS, AMOUNT otherwise system should not upload anything and let the user know with clear message that upload is failed due to missing required columns.
5. WHEN a position file is uploaded THEN the system should check that customfields.csv has columns for LOANID, POSITIONDATE,  at minimum otherwise system should not upload anything and let the user know with clear message that upload is failed due to missing required columns.
6. WHEN a position file is uploaded THEN the system should check that rateschedule.csv has columns for LOANID, POSITIONDATE, TERM, INITIALFIXEDRATEPERIOD, INITIALINTERESTRATE, INDEX, MARGIN, RATECAP, ADJUSTMENTFREQUENCY otherwise system should not upload anything and let the user know with clear message that upload is failed due to missing required columns.
7. WHEN parsing loan.csv and storing it, if any of the required columns is empty, reject that particular record, log the error message mentioning all the columns which are empty and continue loading next records.
8. WHEN parsing paymentschedule.csv and storing it, if any of the required columns is empty, reject that particular record, log the error message mentioning all the columns which are empty and continue loading next records.
9. WHEN parsing customfields.csv and storing it, if any of the required columns is empty, reject that particular record, log the error message mentioning all the columns which are empty and continue loading next records.
10. WHEN parsing rateschedule.csv and storing it, if any of the required columns is empty, reject that particular record, log the error message mentioning all the columns which are empty and continue loading next records.
11. WHEN a position file passes all validations THEN the system SHALL store the file and return a position file ID with upload confirmation
12. WHEN CSV files are parsed THEN the system SHALL validate that all required columns have appropriate data types (numeric, string, date)
13. WHEN loan data is parsed THEN the system SHALL validate that numeric fields contain valid numbers and reject files with invalid numeric data
14. WHEN a position file contains validation errors THEN the system SHALL store the file with an error status and provide detailed error messages indicating which rows and columns have issues
15. WHEN a user retrieves a position file with validation errors THEN the system SHALL return the error details along with the position file metadata
16. WHEN parsing the csv files and loading them, the LOANID column cannot have duplicates in it for loan.csv file and customfields.csv file.
17. The customfields.csv file can have any number of columns in it in addition to LOANID and POSITIONDATE.
18. When the upload is in progress, the system should show current progress to the user to show which file it is currently progressing, which of the files are done and what is the total progress percentage.


### Requirement 2: Position File Metadata Management

**User Story:** As a financial analyst, I want to view position file metadata, so that I can track and organize my position files.

#### Acceptance Criteria

1. WHEN a position file is uploaded THEN the system SHALL generate and store metadata including file name, upload timestamp, file size, total loan count based on loan.csv file and also a flag to indicate if it is used in any model execution or not.
2. WHEN a user retrieves a position file THEN the system SHALL return complete metadata including position file ID, name, upload timestamp, file size, loan count, used in an execution or not and validation status
3. WHEN a user lists all position files THEN the system SHALL return metadata for all position files with pagination support
4. WHEN a user filters position files THEN the system SHALL support filtering by upload date range, file name, and loan count range
5. WHEN position file metadata is retrieved THEN the system SHALL include information about the number of records in each CSV file (loans, payments, custom fields, rate schedules) and validation status.
6. There should also be an option to search for a position file by its name.

### Requirement 3: Position File Data Retrieval

**User Story:** As a model developer, I want to retrieve loan data from position files, so that I can use it in valuation models.

#### Acceptance Criteria

1. WHEN a user requests all loans from a position file THEN the system SHALL return loan data from loans.csv with pagination support
2. WHEN a user requests a specific loan THEN the system SHALL return all data for that loan including core loan info, payment schedule, custom fields, and rate schedule
3. WHEN a user requests payment schedule data THEN the system SHALL return payment schedule information for specified loans
4. WHEN a user requests custom fields THEN the system SHALL return custom field data for specified loans
5. WHEN a user requests rate schedule data THEN the system SHALL return rate schedule information for specified loans
6. WHEN a user requests the entire position file, THEN system SHALL return position metadata as well as data from all csv files.

### Requirement 4: Position File Deletion

**User Story:** As a system administrator, I want to delete position files, so that I can manage storage and remove outdated data.

#### Acceptance Criteria

1. WHEN a user deletes a position file THEN the system SHALL remove all associated data including CSV files and metadata and validation results
2. WHEN a position file is deleted THEN the system SHALL prevent further retrieval of that position file and return a 404 error for subsequent requests
3. If a position file is used in one or more model executions THEN the delete option should not be enabled for users for that particular position file.
4. WHEN a position file is deleted THEN the system SHALL log the deletion action including user, timestamp, and position file ID
5. WHEN a position file is deleted THEN the system SHALL return a confirmation response indicating successful deletion

### Requirement 5: Position File Storage and Retrieval Performance

**User Story:** As a system architect, I want the Position Management Service to handle large position files efficiently, so that the system can scale to support large portfolios.

#### Acceptance Criteria

1. WHEN a position file containing 100,000 loans is uploaded THEN the system SHALL complete upload, validation, and storage within 60 seconds
2. WHEN a user retrieves loan data from a large position file THEN the system SHALL support pagination with configurable page size to limit memory usage
3. WHEN a user queries specific loans THEN the system SHALL return results within 2 seconds for queries on position files with up to 1 million loans
4. WHEN position files are stored THEN the system SHALL use efficient storage mechanisms to minimize disk space usage
5. WHEN multiple concurrent uploads occur THEN the system SHALL handle them without data corruption or loss

### Requirement 6: Position File Update Operations

**User Story:** As a financial analyst, I want to update position file data, so that I can correct errors or add new information.

#### Acceptance Criteria

1. Only the position files which are not used in any model execution yet can be updated. It means the update option should be disabled for all position files which are already used in any model execution.
2. WHEN a position file is updated THEN the system SHALL validate the new data using the same validation rules as initial upload
3. WHEN a position file is updated, the previous data should be deleted and only keep the data from new version for all csv files.
4. WHEN user has only updated the name and position date of the position file, then no need to run validation again.
5. WHEN user has only updated the name and position date of the position file, then no need to parse the csv files again and reload the data again.
5. WHEN a position file is updated THEN the system SHALL return confirmation including the new version number and update timestamp

### Requirement 7: Error Handling and Reporting

**User Story:** As a system operator, I want clear error messages when position file operations fail, so that I can diagnose and resolve issues quickly.

#### Acceptance Criteria

1. WHEN a position file upload fails THEN the system SHALL return a structured error response with error code, message, and details about what validation failed
2. WHEN a CSV file is malformed THEN the system SHALL identify the specific rows and columns with issues and include this information in the error response
3. WHEN a required resource is not found THEN the system SHALL return a 404 error with information about which position file or loan was not found
4. WHEN an internal error occurs THEN the system SHALL log the error with full context and return a 500 error with a request ID for tracking
5. WHEN a user provides invalid input to any API THEN the system SHALL return a 400 error with details about what input was invalid
