# Requirements Document: Risk Valuation Platform

## Introduction

The Risk Valuation Platform is a microservices-based system designed for financial institutions to calculate contractual and expected cash flows for loans. The system processes large volumes of loan position data (Position Files), applies configurable assumptions, and executes custom valuation models to produce cash flow projections. The platform supports asynchronous batch processing with progress tracking, cohort-based loan grouping, and extensible model definitions.

## Glossary

- **Position File**: A ZIP archive containing multiple CSV files (loans.csv, paymentschedule.csv, customfields.csv, rateschedule.csv) representing loan portfolio data
- **Assumption Set**: A collection of assumptions containing key-value pairs (text-based) and key-file pairs (CSV-based) used as inputs to valuation models
- **Valuation Model**: A custom-defined model written in a domain-specific language that defines rules, formulas, and logic to calculate cash flows for loans
- **Cohort**: A logical grouping of loans within a position file that can be processed together or separately
- **Contractual Cash Flow**: Cash flows based on the original loan contract terms without considering prepayment or default
- **Expected Cash Flow**: Cash flows adjusted for expected prepayment, default, and other behavioral assumptions
- **Model Execution**: The process of running a valuation model against loans in a position file using specified assumptions
- **Execution Progress**: Real-time tracking of model execution status including loans processed, remaining, and completion percentage
- **Position Management Service**: Microservice handling CRUD operations for position files
- **Assumption Management Service**: Microservice handling CRUD operations for assumption sets
- **Model Management Service**: Microservice handling CRUD operations for valuation models
- **Model Execution Service**: Microservice handling asynchronous execution of valuation models
- **Cohort Management Service**: Microservice handling CRUD operations for cohorts

## Requirements

### Requirement 1: Position File Management

**User Story:** As a financial analyst, I want to upload and manage loan position files, so that I can organize and track loan portfolios for valuation.

#### Acceptance Criteria

1. WHEN a user uploads a position file THEN the system SHALL validate that it is a ZIP archive containing required CSV files (loans.csv, paymentschedule.csv, customfields.csv, rateschedule.csv)
2. WHEN a position file is uploaded THEN the system SHALL extract and parse all CSV files and store the data in a structured format
3. WHEN a user retrieves a position file THEN the system SHALL return metadata including file name, upload timestamp, total loan count, and file size
4. WHEN a user deletes a position file THEN the system SHALL remove all associated data and prevent further references to that position file
5. WHEN a position file is parsed THEN the system SHALL validate that all required columns exist in each CSV file and reject files with missing columns

### Requirement 2: Assumption Set Management

**User Story:** As a financial analyst, I want to create and manage assumption sets, so that I can apply different scenarios to valuation models.

#### Acceptance Criteria

1. WHEN a user creates an assumption set THEN the system SHALL accept key-value pairs for text-based assumptions and key-file pairs for CSV-based assumptions
2. WHEN a user uploads a CSV file as part of an assumption set THEN the system SHALL validate the CSV format and store it for later retrieval
3. WHEN a user retrieves an assumption set THEN the system SHALL return all assumptions including text values and references to uploaded CSV files
4. WHEN a user updates an assumption set THEN the system SHALL modify the specified assumptions and maintain version history
5. WHEN a user deletes an assumption set THEN the system SHALL remove all associated data and prevent further references to that assumption set

### Requirement 3: Valuation Model Definition

**User Story:** As a model developer, I want to define custom valuation models with formulas and logic, so that I can calculate cash flows according to client-specific requirements.

#### Acceptance Criteria

1. WHEN a user creates a valuation model THEN the system SHALL accept model definitions written in a domain-specific language that supports formulas, conditional logic, and data lookups
2. WHEN a model definition includes data lookups THEN the system SHALL support reading values from position file columns and assumption sets
3. WHEN a model definition includes formulas THEN the system SHALL support arithmetic operations, conditional statements, and aggregation functions
4. WHEN a user saves a model THEN the system SHALL validate the model syntax and reject models with syntax errors
5. WHEN a user retrieves a model THEN the system SHALL return the complete model definition including all formulas and logic

### Requirement 4: Model Execution

**User Story:** As a financial analyst, I want to execute valuation models asynchronously on large loan portfolios, so that I can process complex calculations without blocking the system.

#### Acceptance Criteria

1. WHEN a user initiates a model execution THEN the system SHALL accept a position file, assumption set, model definition, and optional cohort filter
2. WHEN a model execution starts THEN the system SHALL process loans asynchronously and return an execution ID for tracking
3. WHEN a model is executing THEN the system SHALL track progress including total loans, loans processed, loans remaining, and completion percentage
4. WHEN a model execution completes THEN the system SHALL store results and make them available for retrieval
5. WHEN a user queries execution progress THEN the system SHALL return current status including processed count, remaining count, and any errors encountered

### Requirement 5: Cohort Management

**User Story:** As a portfolio manager, I want to group loans into cohorts, so that I can apply different models or assumptions to different segments of my portfolio.

#### Acceptance Criteria

1. WHEN a user creates a cohort THEN the system SHALL accept a position file reference and filtering criteria to define which loans belong to the cohort
2. WHEN a user retrieves a cohort THEN the system SHALL return the cohort definition and the list of loans that match the filtering criteria
3. WHEN a user updates a cohort THEN the system SHALL modify the filtering criteria and recalculate the cohort membership
4. WHEN a user deletes a cohort THEN the system SHALL remove the cohort definition and prevent further references to that cohort
5. WHEN a model execution specifies a cohort THEN the system SHALL execute the model only on loans that belong to that cohort

### Requirement 6: Model Execution Results

**User Story:** As a financial analyst, I want to retrieve and analyze model execution results, so that I can review calculated cash flows and validate model outputs.

#### Acceptance Criteria

1. WHEN a model execution completes THEN the system SHALL store results including calculated values for each loan as defined by the model output specification
2. WHEN a user retrieves execution results THEN the system SHALL return results in a structured format (CSV or JSON) with one row per loan
3. WHEN a user queries results for a specific loan THEN the system SHALL return all calculated values for that loan from the execution
4. WHEN results are retrieved THEN the system SHALL include metadata about the execution including model used, assumptions applied, and execution timestamp
5. WHEN a user exports results THEN the system SHALL generate a downloadable file in the requested format (CSV or JSON)

### Requirement 7: System Architecture and Integration

**User Story:** As a system architect, I want the platform to be built with microservices and support extensibility, so that I can scale components independently and add new models easily.

#### Acceptance Criteria

1. WHEN the system is deployed THEN it SHALL consist of independent microservices (Position, Assumption, Model, Execution, Cohort Management) that communicate via REST APIs
2. WHEN a microservice is updated THEN other microservices SHALL continue functioning without modification
3. WHEN the system processes large position files THEN it SHALL distribute processing across multiple workers to handle high volume
4. WHEN a model execution is in progress THEN the system SHALL provide real-time progress updates without blocking other operations
5. WHEN the frontend communicates with backend services THEN the system SHALL use REST APIs with appropriate error handling and response formats

### Requirement 8: Error Handling and Validation

**User Story:** As a system operator, I want the platform to handle errors gracefully and provide clear feedback, so that I can diagnose and resolve issues quickly.

#### Acceptance Criteria

1. WHEN invalid data is uploaded THEN the system SHALL reject the upload and return a detailed error message indicating what validation failed
2. WHEN a model execution encounters an error processing a loan THEN the system SHALL log the error, continue processing other loans, and report the error in execution results
3. WHEN a user provides invalid input to any API THEN the system SHALL return a structured error response with error code and description
4. WHEN a required resource is not found THEN the system SHALL return a 404 error with information about what resource was missing
5. WHEN a system component fails THEN the system SHALL log the failure and provide status information to other components
