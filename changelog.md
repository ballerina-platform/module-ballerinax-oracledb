# Change Log

This file contains all the notable changes done to the Ballerina oracledb package through the releases.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- [Added Change Data Capture (CDC) listener support for Oracle databases via the Debezium LogMiner adapter](https://github.com/ballerina-platform/ballerina-library/issues/8802)
- Support for Oracle AI Database 26ai (and 23ai) in the CDC listener by upgrading the bundled Debezium connector to 3.5.1.Final.
- [Add the `properties` field to `Options` to pass driver properties](https://github.com/ballerina-platform/ballerina-library/issues/3511)

### Changed
- [Reject `host` and `database` values that contain URL syntax](https://github.com/ballerina-platform/ballerina-library/issues/3511)

### Fixed
- [Fixed GraalVM native image builds, including on GraalVM 25, and the CDC listener in native images](https://github.com/ballerina-platform/ballerina-library/issues/9211)

## [1.16.0]

### Added
- [Add observability metric tags for connection pool metrics](https://github.com/ballerina-platform/ballerina-library/issues/7763)

## [1.15.0]

### Added
- [Add support for calling Oracle PL/SQL functions using the `call` remote method](https://github.com/ballerina-platform/ballerina-library/issues/8635)

## [1.10.0] - 2023-06-30

### Added
- [Add compiler plugin validation to validate spread-field config initialization](https://github.com/ballerina-platform/ballerina-library/issues/4594)

### Changed
- [Support retrieval of enum types](https://github.com/ballerina-platform/ballerina-library/issues/4588)

## [1.7.0] - 2023-02-20

### Changed
- [Remove SQL_901 diagnostic hint](https://github.com/ballerina-platform/ballerina-library/issues/3609)
- [Enable non-Hikari logs](https://github.com/ballerina-platform/ballerina-library/issues/3763)
- [Improve API docs based on Best practices](https://github.com/ballerina-platform/ballerina-library/issues/3857)

## [1.6.2] - 2023-02-09

### Changed
- [Improve API docs based on Best practices](https://github.com/ballerina-platform/ballerina-library/issues/3857)
- [Fix compiler plugin failure when the diagnostic code is null](https://github.com/ballerina-platform/ballerina-library/issues/4054)

## [1.6.1] - 2022-12-01

### Changed
- [Updated API Docs on `oracledb.driver` usages](https://github.com/ballerina-platform/ballerina-library/issues/3710)

## [1.6.0] - 2022-11-29

### Added
- [Support for XA transaction](https://github.com/ballerina-platform/ballerina-library/issues/3599)

### Changed
- [Updated API Docs](https://github.com/ballerina-platform/ballerina-library/issues/3463)

## [1.5.1] - 2022-11-11

### Added
- [Support for XA transaction](https://github.com/ballerina-platform/ballerina-library/issues/3599)

## [1.5.0] - 2022-09-08

### Changed
- [Change default username for client initialization to `sys`](https://github.com/ballerina-platform/ballerina-library/issues/2397)

## [1.4.2] - 2022-11-11

### Added
- [Support for XA transaction](https://github.com/ballerina-platform/ballerina-library/issues/3599)

## [1.4.1] - 2022-06-27

### Changed
- [Fix NullPointerException when retrieving record with default value](https://github.com/ballerina-platform/ballerina-library/issues/2985)

## [1.4.0] - 2022-05-30

### Added
- [Improve DB columns to Ballerina record Mapping through Annotation](https://github.com/ballerina-platform/ballerina-library/issues/2652)

### Changed
- [Fixed compiler plugin validation for `time` module constructs](https://github.com/ballerina-platform/ballerina-library/issues/2893)
- [Fix incorrect code snippet in SQL api docs](https://github.com/ballerina-platform/ballerina-library/issues/2931)

## [1.3.1] - 2022-03-01

### Changed
- [Improve API documentation to reflect query usages](https://github.com/ballerina-platform/ballerina-library/issues/2524)

## [1.3.0] - 2022-01-29

### Changed
- [Fix Compiler plugin crash when variable is passed for `sql:ConnectionPool` and `oracledb:Options`](https://github.com/ballerina-platform/ballerina-library/issues/2536)

## [1.2.1] - 2022-02-03

### Changed
- [Fix Compiler plugin crash when variable is passed for `sql:ConnectionPool` and `oracledb:Options`](https://github.com/ballerina-platform/ballerina-library/issues/2536)

## [1.2.0] - 2021-12-13

### Added
- [Tooling support for OracleDB module](https://github.com/ballerina-platform/ballerina-library/issues/2283)

## [1.1.0] - 2021-11-20

### Changed
- [Change queryRow return type to anydata](https://github.com/ballerina-platform/ballerina-library/issues/2390)
- [Make OutParameter get function parameter optional](https://github.com/ballerina-platform/ballerina-library/issues/2388)

## [1.0.0] - 2021-10-09

### Added
- [Add Nested Table support](https://github.com/ballerina-platform/ballerina-library/issues/1665)
- [Add mix array type support](https://github.com/ballerina-platform/ballerina-library/issues/1816)
- [Add Interval support](https://github.com/ballerina-platform/ballerina-library/issues/1763)
- [Add SSL support](https://github.com/ballerina-platform/ballerina-library/issues/1672)
- [Add support for queryRow](https://github.com/ballerina-platform/ballerina-library/issues/1750)
- [Add xml data type support in oracledb module](https://github.com/ballerina-platform/ballerina-library/issues/1695)
- Basic CRUD functionalities with an Oracle database.
- Insert functionality for complex data types.
- Add code examples for oracle specific data types to Package.md.
- Select functionality for VArrays and Object Types.
- Upgrade ojdbc driver version from 12 to 19.

### Changed
- [Remove support for string parameter in SQL APIs](https://github.com/ballerina-platform/ballerina-library/issues/2010)
