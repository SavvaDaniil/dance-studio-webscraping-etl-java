# Dance Studio Parser — Java ETL

ETL pipeline for collecting, transforming, and loading dance studio data into PostgreSQL.

The project was initially implemented in Python and later migrated to Java as a standalone application. 
The pipeline collects both static and dynamic data from a dance studio website, stores intermediate results in Parquet files and an S3-compatible object storage, transforms and normalizes the data, and finally loads it into PostgreSQL.

The project is designed as a classic **Extract → Transform → Load (ETL)** pipeline and can be extended with **Spring Batch** for job orchestration in the future.

Intermediate storage is implemented in Parquet files and S3-compatible object storage MinIO.

---

## Architecture

```text
                 Dance Studio Website
                          |
            +-------------+-------------+
            |             |             |
            v             v             v
         Prices       Schedules     Workshops
            |             |             |
            +-------------+-------------+
                          |
                       EXTRACT
                          |
                          v
                    Raw Parquet
                          |
                          v
                    MinIO / S3
                          |
                          v
                      TRANSFORM
                          |
            +-------------+-------------+
            |             |             |
            v             v             v
         Prices       Schedules     Workshops
            |             |             |
            +-------------+-------------+
                          |
                    Staging Parquet
                          |
                          v
                    MinIO / S3
                          |
                          v
                        LOAD
                          |
                          v
                     PostgreSQL
```
## ETL stages
### Extract

The Extract stage collects data from the source website.

Static pages are parsed using:
- Jsoup;
- HTTP requests.

Dynamic pages are processed using:
- Playwright;
- Chromium;
- iframe interaction;
- browser-based DOM extraction.

Extracted data is represented by Java domain classes and written to Parquet using Apache Avro schemas.

Example raw objects:
```text
Abonement
ScheduleRow
WorkshopBlock
```

Raw data is stored in:
```text
data/raw/{extract_date}/
```
and uploaded to MinIO:
```text
raw/{extract_date}/
```
Example:
```text
raw/2026-08-18/prices.parquet
raw/2026-08-18/schedules.parquet
raw/2026-08-18/workshops.parquet
```

### Transform

The Transform stage reads raw Parquet data from MinIO.

For the Java implementation, Parquet files downloaded from S3 are temporarily stored locally and then read using the Parquet/Avro reader.

The transformation stage performs:
- string cleanup;
- price conversion;
- time conversion;
- date parsing;
- weekday normalization;
- branch name normalization;
- dance style normalization;
- handling of nullable levels;
- conversion of raw DTOs into staging domain models.

Example:
```text
Abonement
↓
Price


ScheduleRow
↓
Schedule


WorkshopBlock
↓
Workshop
```
Transformed data is written to:
```text
data/staging/{extract_date}/
```
and uploaded to MinIO:
```text
staging/{extract_date}/
```

### Load

The Load stage reads the staging Parquet data and loads it into PostgreSQL.

The target database contains separate entities for:
- prices;
- teachers;
- styles;
- branches;
- levels;
- workshops;
- schedules.

The schedule table references dimension tables using foreign keys.

Conceptually:
```text
teachers
|
|
+------ schedules ------+
|                       |
styles ---------------------+
|                       |
branches -------------------+
|
levels ---------------------+
```
Database schema changes are managed using Liquibase.

## Storage

The project uses MinIO as an S3-compatible object storage.

The bucket contains two logical layers:
```text
raw/
    2026-08-18/
        prices.parquet
        schedules.parquet
        workshops.parquet


staging/
    2026-08-18/
        prices.parquet
        schedules.parquet
        workshops.parquet
```
The same ETL architecture can be used with Amazon S3 or another S3-compatible object storage.

## Parquet and Avro

Apache Parquet is used as the columnar storage format for intermediate ETL data.

Avro schemas define the structure of Parquet records.

Example:
```text
Avro Schema
↓
GenericRecord
↓
Parquet
```
This provides an explicit schema between ETL stages instead of relying only on Java objects.

## Web scraping
### Static content

Static pages are parsed without a browser using Jsoup.

Typical flow:
```text
HTTP request
↓
HTML
↓
Jsoup
↓
DOM selectors
↓
Java objects
```
### Dynamic content

Dynamic schedule and workshop pages are processed using Playwright.

Typical flow:
```text
Playwright
↓
Chromium
↓
JavaScript-rendered page
↓
DOM / iframe
↓
Java objects
```
Playwright is used when the required data is not available in the initial HTML response.
```text
Project structure
src/
└── main/
├── java/
│   └── org/
│       └── dancestudioparser/
│           ├── config/
│           ├── extract/
│           ├── transform/
│           ├── load/
│           └── shared/
│               ├── model/
│               ├── storage/
│               └── util/
│
└── resources/
├── avro-schemas/
└── db/
└── changes/
```
Main components:
```text
Main
├── ExtractPipeline
│    ├── ExtractPrices
│    ├── ExtractSchedules
│    └── ExtractWorkshops
│
├── TransformPipeline
│
└── LoadPipeline
```

## Technologies
### Core
- Java 21
- Maven
### Web scraping
- Playwright
- Jsoup
### Data formats
- Apache Parquet
- Apache Avro
### Storage
- MinIO
- S3 API
### Database
- PostgreSQL
- JDBC
### Database migrations
- Liquibase
### Infrastructure
- Docker
- Docker Compose

## Running locally
1. Start infrastructure

Start PostgreSQL and MinIO using Docker Compose.
```bash
docker compose up -d
```
2. Configure environment

Create a .env file:
```text
BASE_URL=https://example.com


MINIO_ENDPOINT=http://localhost:9000
MINIO_ACCESS_KEY=minioadmin
MINIO_SECRET_KEY=minioadmin
MINIO_BUCKET_NAME=ds-example-etl


DB_URL=jdbc:postgresql://localhost:5432/postgres
DB_USERNAME=postgres
DB_PASSWORD=postgres
```
Use values appropriate for the local environment.

3. Apply database migrations
```bash
   mvn liquibase:update
```
4. Install Playwright browsers
```bash
   mvn exec:java
```
or install the required Playwright browser using the Playwright CLI.

5. Run the application

Run Main.

The pipeline executes:
```text
Extract
↓
Raw Parquet
↓
MinIO
↓
Transform
↓
Staging Parquet
↓
MinIO
↓
Load
↓
PostgreSQL
```
## Data quality

The Transform stage performs basic data validation:
- required fields are checked;
- prices are converted to numeric values;
- duplicate records can be removed during transformation;
- branch and style names are normalized;
- nullable schedule levels are supported;
- invalid source values result in explicit exceptions.

## Why Parquet + S3?

Parquet and S3-compatible object storage were introduced to separate ETL stages.

This provides:
- persistent intermediate data;
- reproducibility of transformations;
- ability to rerun Transform without scraping the website again;
- separation between Extract and Load;
- columnar storage suitable for analytical workloads;
- architecture compatible with cloud object storage.

MinIO is used locally as an S3-compatible storage implementation.

## Future improvements

Possible next steps:
- Spring Boot / Spring Batch integration;
- scheduled ETL execution;
- structured logging;
- retry handling for HTTP and browser operations;
- better data quality checks;
- parallel processing;
- replacing temporary local Parquet files with streaming/object-storage-aware readers;
- Spark/Scala implementation of selected transformation stages;
- deployment to cloud infrastructure.

## Project purpose

The project was created as a practical Data Engineering project to demonstrate:
- ETL pipeline design;
- web scraping;
- data extraction from static and dynamic web pages;
- Parquet-based intermediate storage;
- S3-compatible object storage;
- data transformation;
- PostgreSQL data modeling;
- database migrations;
- Java-based data processing;
- containerized local infrastructure.
