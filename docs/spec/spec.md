# Specification: Ballerina OracleDB Library

_Owners_: @niveathika @RDPerera @shafreenAnfar  
_Reviewers_:  
_Created_: 2022/01/14  
_Updated_: 2026/11/26  
_Edition_: Swan Lake  

## Introduction

This is the specification for the Oracle Database connector of the [Ballerina language](https://ballerina.io/), `ballerinax/oracledb`, which provides a client for Oracle databases built on the `ballerina/sql` library, and a change data capture (CDC) listener for Oracle built on the `ballerinax/cdc` library.

This specification is the contract of the library. It defines the observable behaviour of the connector: the configuration it accepts, how it connects to the database, how it changes the default behaviour of the `ballerina/sql` library, the Oracle-specific values it binds and reads, the errors it returns, and what it rejects at compile time. The behaviour that the connector takes unchanged from `ballerina/sql` is specified in the [SQL specification](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md) and is not repeated here. A behaviour of the implementation that differs from this specification is a bug in the implementation. A behaviour that this specification does not define is a gap in the specification, and is also reported as a bug. Signatures and per-symbol documentation are part of the [API documentation](https://central.ballerina.io/ballerinax/oracledb/latest), and usage examples are part of [Ballerina by Example](https://ballerina.io/learn/by-example/). Neither is repeated here.

The released versions of the specification can be found under the relevant GitHub tag. Changes to the specification follow the proposal process described in the [library development process](https://github.com/ballerina-platform/ballerina-library/blob/main/docs/library-development-process.md). If you have any feedback or suggestions about the library, start a discussion via a [GitHub issue](https://github.com/ballerina-platform/ballerina-library/issues) or in the [Discord server](https://discord.gg/ballerinalang).

### Notation

- The key words MUST, MUST NOT, REQUIRED, SHALL, SHALL NOT, SHOULD, SHOULD NOT, RECOMMENDED, MAY and OPTIONAL are interpreted as described in [RFC 2119](https://www.rfc-editor.org/rfc/rfc2119) and [RFC 8174](https://www.rfc-editor.org/rfc/rfc8174) when, and only when, they appear in all capitals. Other statements of behaviour in the present tense are also normative.
- Examples, notes and the overview are informative.
- "SQL §*n*" refers to section *n* of the [SQL specification](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md), and links to it. A table row of the SQL specification is identified by the value of its first cell, as described in [SQL §17.1](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#171-description).
- _Implementation-defined_ behaviour is chosen and documented by the implementation; _unspecified_ behaviour must not be relied on. _Driver-defined_ behaviour is that of the Oracle JDBC thin driver in use.

## Contents

- [1. Overview](#1-overview)
- [2. Terminology](#2-terminology)
- [3. Client](#3-client)
    - [3.1. Description](#31-description)
    - [3.2. Configuration](#32-configuration)
    - [3.3. Driver](#33-driver)
    - [3.4. Connection URL](#34-connection-url)
    - [3.5. Operations](#35-operations)
    - [3.6. Compile-time validation](#36-compile-time-validation)
    - [3.7. Errors](#37-errors)
    - [3.8. Interactions](#38-interactions)
- [4. Connection options](#4-connection-options)
    - [4.1. Description](#41-description)
    - [4.2. Configuration](#42-configuration)
    - [4.3. Driver properties](#43-driver-properties)
    - [4.4. XA data source](#44-xa-data-source)
    - [4.5. Compile-time validation](#45-compile-time-validation)
    - [4.6. Errors](#46-errors)
    - [4.7. Interactions](#47-interactions)
- [5. SSL/TLS](#5-ssltls)
    - [5.1. Description](#51-description)
    - [5.2. Configuration](#52-configuration)
    - [5.3. Behaviour](#53-behaviour)
    - [5.4. Errors](#54-errors)
- [6. Parameter binding](#6-parameter-binding)
    - [6.1. Description](#61-description)
    - [6.2. Arrays](#62-arrays)
    - [6.3. Interval values](#63-interval-values)
    - [6.4. Object values](#64-object-values)
    - [6.5. Collection values](#65-collection-values)
    - [6.6. Other values](#66-other-values)
    - [6.7. Errors](#67-errors)
- [7. Result mapping](#7-result-mapping)
    - [7.1. Description](#71-description)
    - [7.2. Result conversion](#72-result-conversion)
    - [7.3. Oracle column types](#73-oracle-column-types)
    - [7.4. Errors](#74-errors)
- [8. Stored procedure calls](#8-stored-procedure-calls)
    - [8.1. Description](#81-description)
    - [8.2. Behaviour](#82-behaviour)
    - [8.3. OUT parameter classes](#83-out-parameter-classes)
    - [8.4. Compile-time validation](#84-compile-time-validation)
    - [8.5. Errors](#85-errors)
- [9. Connector contract](#9-connector-contract)
    - [9.1. Description](#91-description)
    - [9.2. Obligations](#92-obligations)
    - [9.3. Override points](#93-override-points)
- [10. Observability](#10-observability)
    - [10.1. Description](#101-description)
    - [10.2. Metric tags](#102-metric-tags)
- [11. Change data capture listener](#11-change-data-capture-listener)
    - [11.1. Description](#111-description)
    - [11.2. Configuration](#112-configuration)
    - [11.3. Behaviour](#113-behaviour)
    - [11.4. Errors](#114-errors)
    - [11.5. Interactions](#115-interactions)
- [12. Security considerations](#12-security-considerations)
- [13. Planned changes](#13-planned-changes)
- [References](#references)

## 1. Overview

The `oracledb:Client` class includes `sql:Client`. It connects to an Oracle database through the Oracle JDBC thin driver and a connection pool of the `ballerina/sql` library, and executes the operations of `sql:Client` (`query`, `queryRow`, `execute`, `batchExecute`, `call` and `close`) as specified in the SQL specification. This specification states how the client is configured, how its configuration becomes a connection descriptor and driver properties, and where its behaviour differs from the default behaviour of the SQL specification: SQL arrays are not bound, Oracle `INTERVAL` values are bound and read as records, Oracle object, `VARRAY` and nested table values have typed values of their own, and some Oracle column types map to JDBC types in ways that affect result mapping.

The `oracledb:CdcListener` class is a listener of the `ballerinax/cdc` library that captures row changes from the Oracle redo logs through LogMiner. This specification states its Oracle-specific configuration and validation; services, events and the common configuration are specified by the `ballerinax/cdc` library.

## 2. Terminology

The terms of [SQL §2](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#2-terminology) apply. In addition:

| Term | Meaning |
|---|---|
| Driver | The Oracle JDBC thin driver on the program's class path. |
| Driver property | A property of the Oracle data source, or a connection property within its `connectionProperties`, set by the connector from its configuration. |
| Connect descriptor | The `DESCRIPTION` part of the connection URL, which names the protocol, host, port and service ([§3.4](#34-connection-url)). |
| Interval record | A value of `oracledb:IntervalYearToMonth` or `oracledb:IntervalDayToSecond`. |
| Collection | An Oracle `VARRAY` or nested table value. |
| Debezium property | A configuration property of the Debezium Oracle connector, which the CDC listener runs. |
| Database listener | The Oracle Net listener process at `host` and `port` that accepts connections for the database's services. |

## 3. Client

### 3.1. Description

`oracledb:Client` is a client of an Oracle database. Its initializer builds a connection URL and driver properties from its parameters and creates the client through the `sql` library ([SQL §3.3.1](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#331-creation)).

### 3.2. Configuration

The initializer takes the following parameters.

| Parameter | Type | Default | Meaning |
|---|---|---|---|
| `host` | `string` | `"localhost"` | Host name or IP address of the database server. Placed in the connect descriptor as given ([§3.4](#34-connection-url)). |
| `user` | `string?` | `"sys"` | User name. `()` means no user is given to the driver. `sys` is an Oracle administrative account. The database admits a login as `sys` only with an administrative role, which the client cannot request ([§4.3](#43-driver-properties) rule 5), so a client that does not give `user` fails to connect (for example with ORA-28009); a program MUST give `user` ([§12](#12-security-considerations)). |
| `password` | `string?` | `()` | Password. `()` means no password is given to the driver. |
| `database` | `string?` | `()` | Service name of the database, placed in the connect descriptor as `SERVICE_NAME`. See [§3.4](#34-connection-url) rule 3 for `()` and `""`. |
| `port` | `int` | `1521` | Port of the database listener, placed in the connect descriptor as given. |
| `options` | `oracledb:Options?` | `()` | Connection options ([§4](#4-connection-options)). |
| `connectionPool` | `sql:ConnectionPool?` | `()` | Pool configuration ([SQL §4](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#4-connection-pool)). `()` means the global pool configuration ([SQL §4.5](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#45-global-pool-configuration)). |

### 3.3. Driver

1. The connector does not contain the driver. The program MUST provide it, for example by importing `ballerinax/oracledb.driver`, or by adding the Oracle JDBC driver JAR as a platform dependency. Binding and reading XML values additionally needs the Oracle XML JARs (`xdb` and `xmlparserv2`), which `ballerinax/oracledb.driver` contains ([§6.6](#66-other-values)).
2. The connector always gives the data source class name `oracle.jdbc.pool.OracleDataSource`, or `oracle.jdbc.xa.client.OracleXADataSource` when `useXADatasource` is `true` ([§4.4](#44-xa-data-source)). The URL, the user, the password and the driver properties are therefore set as data source properties ([SQL §4.7](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#47-pool-creation) step 7).
3. If the data source class cannot be loaded, the initializer returns an `sql:ApplicationError` ([SQL §4.10](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#410-errors)).

### 3.4. Connection URL

The connector builds the URL as follows:

1. The URL is `jdbc:oracle:thin:@` followed by the connect descriptor `(DESCRIPTION=(ADDRESS=(PROTOCOL=<protocol>)(PORT=<port>)(HOST=<host>))(CONNECT_DATA=(SERVICE_NAME=<database>)))`.
2. `<protocol>` is `TCPS` when `options` is given and has an `ssl` field ([§5](#5-ssltls)), and `TCP` otherwise. `<port>` is the decimal representation of `port` and `<host>` is `host`, as given; a port that is not a valid port number makes the driver fail to connect.
3. `<database>` is `database` as given. When `database` is `()`, the descriptor has no `SERVICE_NAME`, and when it is `""`, an empty `SERVICE_NAME`; in both cases the database listener connects to its default service, if it has one.
4. The connector does not escape or encode `host` or `database`; they are inserted into the connect descriptor as given and MUST be trusted input ([§12](#12-security-considerations)).
5. When `host` or `database` contains one of the characters `/`, `?`, `&`, `;`, `=`, `(`, `)`, `#` and `,`, the initializer returns an `sql:ApplicationError` before the pool is created. `host` is checked before `database`, and the message names the field of the first value that contains such a character, and that character, but not the value. Driver properties are set through `properties` ([§4.3](#43-driver-properties) rule 6).

The URL and the driver options map are the pool key of the client ([SQL §4.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#46-pool-selection) rule 2); `user` and `password` are not part of it.

### 3.5. Operations

1. `query`, `queryRow`, `execute`, `batchExecute`, `call` and `close` behave as specified in [SQL §3](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#3-client) and [SQL §8](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#8-query) to [SQL §13](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#13-transactions), with the connector's binding ([§6](#6-parameter-binding)), result conversion ([§7](#7-result-mapping)) and procedure call behaviour ([§8](#8-stored-procedure-calls)).
2. The client requests generated keys for both `execute` and `batchExecute`, so `lastInsertId` is set as specified in [SQL §10.4](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#104-generated-keys). The connector does not offer the `sql:GeneratedKeysMode` option of [SQL §10.4](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#104-generated-keys) rule 7, so the requests cannot be limited to `INSERT` statements. For an `INSERT` into a table, the driver reports the `ROWID` of the inserted row as the generated key, so `lastInsertId` is that row ID as a `string`.

### 3.6. Compile-time validation

The `ballerinax/oracledb` compiler plugin checks each `new` expression whose type is `oracledb:Client`. It checks the `connectionPool` argument when it is a mapping constructor, given as a named argument or as the seventh positional argument in a call without named arguments. For each field whose value is a numeric literal, optionally preceded by a unary `-`, it reports the diagnostics of the [SQL §4.9](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#49-compile-time-validation) rows `SQL_101`, `SQL_102` and `SQL_103` under their conditions, and [SQL §4.9](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#49-compile-time-validation) rules 1 and 2 apply.

1. A numeric literal is checked by its value, whatever its form: a hexadecimal literal such as `0x10` is checked as `16`, and a literal outside the range of a 32-bit integer is checked by its value. Fields given through a spread are not checked. Nothing else makes the build fail.
2. The `options` argument is checked as specified in [§4.5](#45-compile-time-validation).

These conditions are those of the runtime checks of [SQL §4.7](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#47-pool-creation) step 3, which still apply to values the plugin does not check. A `sql:ConnectionPool` variable declaration is checked by the `sql` compiler plugin ([SQL §4.9](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#49-compile-time-validation)).

### 3.7. Errors

| Condition | Error |
|---|---|
| The data source class cannot be loaded (no driver) | `sql:ApplicationError`, returned by the initializer |
| `host` or `database` contains URL syntax ([§3.4](#34-connection-url) rule 5) | `sql:ApplicationError`, returned by the initializer |
| The first connection cannot be opened, including an unreachable host, an unknown service, failed authentication and a failed TLS handshake | As specified in [SQL §4.10](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#410-errors): an `sql:ApplicationError` when `initializationFailTimeout` is greater than `0`, otherwise an `sql:DatabaseError` |
| Any other failure | As specified in [SQL §15](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#15-errors) |

### 3.8. Interactions

- A client given no `connectionPool` uses the global pool configuration, so it shares a pool with the other such clients whose URL and driver options map are equal ([SQL §4.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#46-pool-selection)). A client whose `user` or `password` differs from those of such a pool is handled as [SQL §4.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#46-pool-selection) rule 6 states.
- `options` are part of the pool key through the driver options map ([§4.3](#43-driver-properties)): two clients whose `options` give different driver options maps use different pools. Two `loginTimeout` values that both leave the property unset give the same map. Whether clients share a pool is specified in [SQL §4.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#46-pool-selection).

### 3.9. Example: Client creation

```ballerina
import ballerinax/oracledb;
import ballerinax/oracledb.driver as _;

# Creates a client of the `FREEPDB1` service with a pool of at most five connections.
function createShopClient() returns oracledb:Client|error {
    return new ("db.example.com", "app", "secret", "FREEPDB1", 1521, connectionPool = {maxOpenConnections: 5});
}
```

The URL is `jdbc:oracle:thin:@(DESCRIPTION=(ADDRESS=(PROTOCOL=TCP)(PORT=1521)(HOST=db.example.com))(CONNECT_DATA=(SERVICE_NAME=FREEPDB1)))` ([§3.4](#34-connection-url) rules 1 and 2), no driver property is set because `options` is `()` ([§4.3](#43-driver-properties) rule 1), and the client gets a pool of its own because its pool configuration is written inline ([SQL §4.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#46-pool-selection)).

## 4. Connection options

### 4.1. Description

`oracledb:Options` configures the connection to the database. The connector converts it to driver properties and pool properties.

### 4.2. Configuration

`oracledb:Options` is a closed record. Time values are in seconds.

| Field | Type | Default | Meaning |
|---|---|---|---|
| `ssl` | `oracledb:SecureSocket` | absent | TLS configuration ([§5](#5-ssltls)). Present means the connection uses `TCPS`; absent means `TCP`, which is not encrypted by TLS. TLS is used only when configured, as other Ballerina clients require an explicit secure configuration. |
| `loginTimeout` | `decimal` | `0` | Deprecated: it does not limit the time to log in, which the pool's `connectionTimeout` bounds ([§4.7](#47-interactions)). Set as the data source property `loginTimeout` when not negative ([§4.3](#43-driver-properties) rule 2.1); a negative value sets nothing. |
| `autoCommit` | `boolean` | `true` | Deprecated: commits are controlled with Ballerina transactions ([SQL §13](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#13-transactions)). Auto-commit mode of the pool's connections ([§4.3](#43-driver-properties) rule 3). When `false`, a statement executed outside a transaction is not committed ([§4.7](#47-interactions)). |
| `connectTimeout` | `decimal` | `30` | Timeout for establishing the network connection to the database listener. `0` means no timeout. A negative value means the driver's default. |
| `socketTimeout` | `decimal` | absent | Timeout for each read from the connection's socket. Absent, `0` or a negative value means no timeout. |
| `useXADatasource` | `boolean` | `false` | When `true`, the XA data source class is used ([§4.4](#44-xa-data-source)). |
| `properties` | `map<string\|int\|boolean>` | absent | Further connection properties of the Oracle JDBC driver, such as `oracle.jdbc.defaultRowPrefetch` ([§4.3](#43-driver-properties) rule 6). Absent means none. |

A negative value of `connectTimeout`, `socketTimeout` or `loginTimeout` has the meaning stated in its row, and the initializer logs a warning for it ([§4.6](#46-errors)).

### 4.3. Driver properties

1. When `options` is `()`, the connector sets no driver property and no pool property; the driver defaults apply, and the connection uses `TCP`.
2. When `options` is given, the connector sets the following data source properties:
    1. `loginTimeout`: `loginTimeout` in seconds, when it is not negative. The pool then sets the data source login timeout from its own `connectionTimeout`, so this property has no effect ([§4.7](#47-interactions)).
    2. `connectionProperties`: a property set holding the connection properties of rule 2.3, when it has at least one entry.
    3. The connection properties are `oracle.net.CONNECT_TIMEOUT`, set to `connectTimeout` in milliseconds when it is not negative; `oracle.jdbc.ReadTimeout`, set to `socketTimeout` in milliseconds when it is present and not negative; `autoCommit`, always set to the value of `autoCommit`; the TLS properties of [§5.3](#53-behaviour) when `ssl` is present; and the entries of `properties` (rule 6).
3. When `options` is given, the connector also gives the pool the property `autoCommit` with the value of `autoCommit`. It gives the pool no `connectionTimeout`: the wait for a pool connection is set by the `connectionTimeout` field of the pool configuration alone ([SQL §4.7](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#47-pool-creation)), and no option makes client creation fail through the pool.
4. A time value is converted to milliseconds by converting the `decimal` to a 64-bit floating-point number, multiplying it by `1000`, and truncating towards zero.
5. No other driver property can be set through the client except through `properties` (rule 6). The driver defaults apply to all others.
6. When `properties` is given, each of its entries is set as a connection property with the entry's name and the string form of its value, except an entry that is ignored. Names are compared as given, with case. An entry is ignored when its name:
    1. is the name of a connection property that rule 2.3 sets from a field of `oracledb:Options`, which then replaces the entry;
    2. is `oracle.net.CONNECT_TIMEOUT`, or `oracle.jdbc.ReadTimeout` while `socketTimeout` is present, also when the field's value sets no property; or
    3. is `user` or `password`.

   Whether the driver rejects an entry whose name it does not know is driver-defined; a value that the driver rejects is reported as in [§4.6](#46-errors).

### 4.4. XA data source

1. When `useXADatasource` is `true`, the data source class is `oracle.jdbc.xa.client.OracleXADataSource`.
2. When the Ballerina transaction manager is enabled, the pool is an XA pool ([SQL §4.8](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#48-xa-data-sources)), and transactions follow [SQL §13](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#13-transactions).
3. The XA data source requires the Ballerina transaction manager ([SQL §4.8](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#48-xa-data-sources)), because every statement in a Ballerina `transaction` block is part of the transaction that the manager coordinates. Without the transaction manager, the result is driver-defined: with the Oracle JDBC driver 23, the first connection cannot be opened, and the initializer returns the error of [SQL §4.10](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#410-errors) (an `sql:ApplicationError` with the default `initializationFailTimeout`).

### 4.5. Compile-time validation

The compiler plugin checks a mapping constructor that is the `options` argument of an `oracledb:Client` `new` expression (as a named argument, or as the sixth positional argument in a call without named arguments), or the initializer of a variable declaration whose type is `oracledb:Options` or a union containing it. For each field whose value is a numeric literal, optionally preceded by a unary `-`:

| Code | Field | Condition | Kind |
|---|---|---|---|
| `ORACLEDB_101` | `connectTimeout`, `loginTimeout`, `socketTimeout` | value less than `0` | error |

Rule 1 of [§3.6](#36-compile-time-validation) and [SQL §4.9](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#49-compile-time-validation) rules 1 and 2 apply.

### 4.6. Errors

The options, including the entries of `properties`, are not validated at run time; a negative timeout only makes the initializer log a warning ([§4.2](#42-configuration)). A value that the driver rejects makes the initializer fail with the error of [SQL §4.10](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#410-errors) for a connection that cannot be opened.

### 4.7. Interactions

- A read that exceeds `socketTimeout` during an operation is a database error: the operation returns an `sql:DatabaseError` ([SQL §15.3](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#153-mapping)).
- With `autoCommit` `false`, a statement executed outside a transaction is not committed: its effect is visible only on its connection, and it is rolled back when the connection is returned to the pool, so the operation succeeds but its effect is lost. In a transaction ([SQL §13](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#13-transactions)), the effect is committed when the transaction commits.
- The pool's `connectionTimeout` ([SQL §4.2](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#42-configuration)) also limits the time to log in; the driver reports a login that exceeds it as a failure to connect.

## 5. SSL/TLS

### 5.1. Description

`oracledb:SecureSocket` makes the connection to the database use TLS (`TCPS`), and configures the key store and trust store of the driver.

### 5.2. Configuration

`oracledb:SecureSocket` is a closed record.

| Field | Type | Default | Meaning |
|---|---|---|---|
| `key` | `crypto:KeyStore` | absent | Key store holding the client certificate and key, for client authentication. Absent means the key store that a `properties` entry `javax.net.ssl.keyStore` names ([§4.3](#43-driver-properties) rule 6), or else the driver's default. A `properties` entry `oracle.net.wallet_location` makes the driver take the key store from the wallet instead, also when `key` is given. |
| `cert` | `crypto:TrustStore` | absent | Trust store holding the certificates that the server certificate is verified against. Absent means the trust store that a `properties` entry `javax.net.ssl.trustStore` names ([§4.3](#43-driver-properties) rule 6), or else the driver's default trust store, which is that of the JVM. A `properties` entry `oracle.net.wallet_location` makes the driver take the trust store from the wallet instead, also when `cert` is given. |

### 5.3. Behaviour

1. When `ssl` is present, the connect descriptor uses the protocol `TCPS` ([§3.4](#34-connection-url) rule 2), also when `ssl` is `{}`. The database listener at `host` and `port` MUST then accept `TCPS` connections.
2. When `key` is given, the connector sets the connection properties `javax.net.ssl.keyStore` to its `path` and `javax.net.ssl.keyStorePassword` to its `password`, and `javax.net.ssl.keyStoreType` to the store type of rule 4.
3. When `cert` is given, the connector sets `javax.net.ssl.trustStore`, `javax.net.ssl.trustStorePassword` and `javax.net.ssl.trustStoreType` in the same way.
4. The store type is derived from the end of the `path`: `PKCS12` for `.p12` and `.pfx`, `JKS` for `.jks`, and `SSO` (an Oracle wallet) for `.sso`. For any other path, the store type property is not set, and the driver's default store type applies.
5. The driver verifies the server certificate against the trust store. The connector sets no connection property that requests a match of the server's distinguished name against `host`, such as `oracle.net.ssl_server_dn_match`; whether the driver checks it is _unspecified_ ([§12](#12-security-considerations)).
6. The key store and trust store files are read by the driver when a connection is opened, not when the initializer is called.

### 5.4. Errors

| Condition | Error |
|---|---|
| The TLS handshake fails, the server certificate cannot be verified, or a key store or trust store cannot be read, while the pool opens its first connection | As specified in [SQL §4.10](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#410-errors): `sql:ApplicationError` when `initializationFailTimeout` is greater than `0`, otherwise `sql:DatabaseError`, returned by the initializer |
| The same failure while a later connection is opened during an operation | `sql:DatabaseError`, returned by the operation ([SQL §3.4](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#34-concurrency)) |
| A `TCPS` connection to a database listener that accepts only `TCP` | As specified in [SQL §4.10](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#410-errors): `sql:ApplicationError` when `initializationFailTimeout` is greater than `0`, otherwise `sql:DatabaseError`, returned by the initializer |

## 6. Parameter binding

### 6.1. Description

Parameters are bound as specified in [SQL §6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#6-parameter-binding), except that the connector rejects SQL arrays, binds interval records, and binds its own typed values for Oracle object, `VARRAY` and nested table values.

### 6.2. Arrays

The connector changes the following rows and rules of [SQL §6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#6-parameter-binding):

1. Every array parameter of [SQL §6.5](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#65-arrays) (`string?[]`, `int?[]`, `boolean?[]`, `float?[]`, `decimal?[]` and `byte[]?[]`) is rejected with an `sql:UnsupportedTypeError`, instead of being bound as an SQL `ARRAY`.
2. The typed array values `sql:VarcharArrayValue`, `sql:IntegerArrayValue`, `sql:BooleanArrayValue`, `sql:FloatArrayValue`, `sql:DecimalArrayValue` and `sql:BinaryArrayValue` of [SQL §6.7](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#67-typed-array-values) are rejected with an `sql:UnsupportedTypeError`.
3. The other typed array values of [SQL §6.7](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#67-typed-array-values), and the deprecated `sql:ArrayValue` ([SQL §6.8](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#68-deprecated-array-value)), are bound as [SQL §6.7](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#67-typed-array-values) and [SQL §6.8](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#68-deprecated-array-value) state. The driver does not create an SQL array from an element type name, so the operation returns an `sql:DatabaseError`.
4. The statement is not executed, as specified in [SQL §6.2](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#62-binding-procedure) rule 3.

An Oracle collection is bound with `oracledb:VarrayValue` or `oracledb:NestedTableValue` ([§6.5](#65-collection-values)). The binding of every other value is that of [SQL §6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#6-parameter-binding), except as stated in [§6.3](#63-interval-values) and [§6.6](#66-other-values).

### 6.3. Interval values

An interval record is a record parameter ([SQL §6.2](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#62-binding-procedure) rule 2.4) that the connector binds. A record value is an interval record when its type is `oracledb:IntervalYearToMonth` or `oracledb:IntervalDayToSecond`, recognised by module and name ([SQL §17.3](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#173-fixed-behaviour)); a record type of another module with one of these names, and any other record value, are rejected with an `sql:UnsupportedTypeError`.

`oracledb:IntervalYearToMonth` and `oracledb:IntervalDayToSecond` are closed records:

| Record | Field | Type | Default | Meaning |
|---|---|---|---|---|
| `oracledb:IntervalYearToMonth` | `sign` | `oracledb:Sign` (`+1\|-1`) | `+1` | Sign of the interval. |
| | `years` | `int:Unsigned32` | absent | Years. Absent means `0`. |
| | `months` | `int:Unsigned32` | absent | Months. Absent means `0`. |
| `oracledb:IntervalDayToSecond` | `sign` | `oracledb:Sign` | `+1` | Sign of the interval. |
| | `days`, `hours`, `minutes` | `int:Unsigned32` | absent | Days, hours and minutes. Absent means `0`. |
| | `seconds` | `decimal` | absent | Seconds, with a fractional part. Absent means `0`. |

1. An `oracledb:IntervalYearToMonth` value is bound as the string `<y>-<m>`, preceded by `-` when `sign` is `-1`, where the total number of months *t* = `years` × 12 + `months`, *y* = *t* div 12 and *m* = *t* mod 12. The database converts the string to the type of the target.
2. An `oracledb:IntervalDayToSecond` value is bound as the string `<d> <h>:<m>:<s>`, preceded by `-` when `sign` is `-1`. The total duration is computed in seconds as a 64-bit floating-point number from all fields, and split into whole days *d*, hours *h* (0–23), minutes *m* (0–59), and seconds *s* (0 up to 60, with the fractional part). How precisely the fractional seconds are kept is _unspecified_.
3. `()` given for an interval record is bound as SQL `NULL` ([SQL §6.2](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#62-binding-procedure) rule 2.1).
4. An interval record given as the IN value of an `sql:InOutParameter` is registered as the Oracle type `INTERVAL YEAR TO MONTH` or `INTERVAL DAY TO SECOND` ([§8.2](#82-behaviour) rule 4).

### 6.4. Object values

`oracledb:ObjectTypeValue` binds an Oracle object value. Its `value` is an `oracledb:ObjectType?`, a closed record with the fields `typename` (`string`, Required), the name of the Oracle object type, and `attributes` (`anydata[]?`, Required), the attribute values in the order in which the type declares them.

1. The connector creates an Oracle object of the type named by `typename` in upper case, from the attribute values converted as follows: an `int` as a 64-bit integer, a `float` as a 64-bit floating-point number, a `decimal` as an exact decimal, a `string` as a string, a `boolean` as `1` or `0`, a `byte[]` as binary, a `time:Date`, `time:Civil` or `time:Utc` value as a date-time, `()` as `NULL`, and any other array as the attribute values of a nested object, converted by the same rules. A `RAW` attribute can also be given as a `string` of hexadecimal digits, which the database converts. `attributes` `()` creates an object without attribute values.
2. An attribute value of any other type, such as a mapping that is not a `time` record, results in an `sql:UnsupportedTypeError`, and a value that the driver cannot convert to the type of its attribute in an `sql:ConversionError`.
3. An object type that does not exist results in an `sql:DatabaseError`. How the driver handles a number of attribute values that differs from the number of attributes of the type is driver-defined; for example, the Oracle JDBC driver 23 sets missing trailing attributes to `NULL`.
4. An `oracledb:ObjectTypeValue` whose `value` is `()` is bound as SQL `NULL`, as `()` given as the parameter is.

### 6.5. Collection values

`oracledb:VarrayValue` binds an Oracle `VARRAY` value, and `oracledb:NestedTableValue` an Oracle nested table value. The `value` of each is a closed record, `oracledb:Varray?` or `oracledb:NestedTableType?`, with the fields `name` (`string`, Required), the name of the collection type, and `elements` (Required), the elements as a `string?[]`, `int?[]`, `boolean?[]`, `float?[]`, `decimal?[]` or `byte[]?[]` value, or `()`.

1. The connector creates a collection of the type named by `name` in upper case. Each element is passed as its value, with `()` as `NULL`. A `byte[]` value given as `elements` is a single binary element.
2. `elements` `()` binds a `NULL` collection, and an empty array binds an empty collection.
3. A collection type that does not exist, more elements than the maximum size of a `VARRAY` type, or elements that the driver cannot convert to the element type result in an `sql:DatabaseError`.
4. An `oracledb:VarrayValue` or `oracledb:NestedTableValue` whose `value` is `()` is bound as SQL `NULL`.

### 6.6. Other values

1. An `xml` value is bound as an `SQLXML` value holding its XML serialization. When the Oracle XML JARs are not on the class path, the operation returns an `sql:DataError`.
2. A `time:TimeOfDay` value is bound as [SQL §6.4](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#64-time-types) rule 2 states; Oracle has no `TIME` column type, so the database converts the value to the type of the target.
3. The `boolean`, `time:Civil` with `utcOffset`, `sql:StructValue` and `sql:RowValue` bindings of [SQL §6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#6-parameter-binding) are passed to the driver unchanged; whether the database accepts them for a given target is driver-defined.

### 6.7. Errors

| Condition | Error |
|---|---|
| An array parameter, or a typed array value of [§6.2](#62-arrays) rule 2 | `sql:UnsupportedTypeError`, returned |
| Another typed array value, or an `sql:ArrayValue` | `sql:DatabaseError`, returned |
| A record parameter that is not an interval record or a `time` record | `sql:UnsupportedTypeError`, returned |
| An object attribute of an unsupported type | `sql:UnsupportedTypeError`, returned |
| An object attribute value the driver cannot convert | `sql:ConversionError`, returned |
| An object or collection type that does not exist, or a collection with more elements than its type allows | `sql:DatabaseError`, returned |
| Any other binding failure | As specified in [SQL §6.9](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#69-errors) |

### 6.8. Example: Interval and collection values

```ballerina
import ballerina/sql;
import ballerinax/oracledb;

# Records a subscription with its duration and its tags.
function addSubscription(oracledb:Client db, int id, string[] tags) returns sql:ExecutionResult|sql:Error {
    oracledb:IntervalYearToMonth duration = {years: 1, months: 14};
    oracledb:VarrayValue tagValues = new ({name: "tag_list", elements: tags});
    return db->execute(`INSERT INTO subscriptions (id, duration, tags) VALUES (${id}, ${duration}, ${tagValues})`);
}
```

`duration` is bound as the string `2-2`, the 26 months split into years and months ([§6.3](#63-interval-values) rule 1), and `tagValues` as a collection of the type `TAG_LIST` ([§6.5](#65-collection-values) rule 1). Passing `tags` itself, as in `` `... VALUES (${id}, ${duration}, ${tags})` ``, returns an `sql:UnsupportedTypeError` ([§6.2](#62-arrays) rule 1).

## 7. Result mapping

### 7.1. Description

Results are mapped as specified in [SQL §7](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#7-result-mapping). This section states the connector's result conversion, which changes the conversion of some JDBC types, and the JDBC types that the driver reports for Oracle column types, which select the rows of [SQL §7.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#76-column-conversion) and [SQL §7.7](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#77-unmatched-columns) that apply.

### 7.2. Result conversion

1. The connector supplies its own result conversion and an `sql:CustomResultIterator`, `oracledb:CustomResultIterator`, so its conversion applies to the rows of `query` streams, to `queryRow`, to the `queryResult` streams of `call`, to OUT and INOUT parameters, and to the rows of the stream of an `sql:CursorOutParameter` ([SQL §17.5](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#175-interactions)).
2. The conversion is that of [SQL §7.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#76-column-conversion), with the following changes to its rows:
    1. `NUMERIC`, `DECIMAL` to `int`: accepted. The value is converted to its integer part, truncated towards zero, as a 64-bit signed integer; a value whose integer part is outside that range results in an `sql:TypeMismatchError`.
    2. `NUMERIC`, `DECIMAL` to `string`: the plain decimal representation of the value, without an exponent. The number of fractional digits is that of the value the driver returns; for example, `NUMBER(5,2)` `1.50` is read as `"1.5"`.
    3. `TIMESTAMP` to `time:Date`: accepted; the date fields of the value.
    4. `STRUCT`: the attributes are assigned to the fields of the target record type by position, as [SQL §7.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#76-column-conversion) rule 4 states. A numeric attribute is converted to an `int` field by truncating towards zero to a 64-bit integer, to a `float` field as the nearest 64-bit floating-point value, and to a `decimal` field exactly; a numeric attribute is converted to a `boolean` field as `true` when it is `1` and `false` otherwise; a character attribute to a `string` field; a nested object to a field of a record type by the same rules; and `NULL` to `()`. A field type with `()` is handled as its other member type. Any other field type results in an `sql:Error`.
    5. `ARRAY`: the element type of the result is selected by the target type, not only by the elements the driver returns: numeric elements are converted to `int[]` (truncated towards zero), `float[]`, `decimal[]` or `anydata[]` (as `decimal`) targets, and to `boolean[]` targets as `true` for `1` and `false` otherwise; character elements to `string[]` or `anydata[]` targets; and binary elements to `byte[][]` or `anydata[]` targets. The optional forms, such as `int?[]`, are accepted the same way. Any other target type results in an `sql:UnsupportedTypeError`. [SQL §7.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#76-column-conversion) rule 3.2 to rule 3.4 apply.
    6. `SQLXML` to `xml`: the XML value. When the Oracle XML JARs are not on the class path, the operation returns an `sql:DataError`.
    7. `NUMERIC`, `DECIMAL` to `float`: accepted; the nearest 64-bit floating-point value.
3. The Oracle types that the driver reports as vendor-specific JDBC types are converted as follows; for each, the default type of [SQL §7.7](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#77-unmatched-columns) is that of "any other JDBC type", `string`:

    | Oracle type | Target type | Conversion |
    |---|---|---|
    | `TIMESTAMP WITH TIME ZONE` | `time:Civil` | The date and time fields with fractional seconds, `utcOffset` set to the offset of the value, and `timeAbbrev` set to the offset in `±hh:mm` form. |
    | | `string` | The driver's string form: `yyyy-mm-dd hh:mm:ss.f…`, a space, and the offset as `+h:mm` or `-h:mm`, or a region name; for example `2021-02-03 10:20:30.25 +5:30`. |
    | | `time:Utc`, `int` | As the [SQL §7.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#76-column-conversion) rows `TIMESTAMP_WITH_TIMEZONE`; a `time:Utc` target gets the instant of the value. |
    | `TIMESTAMP WITH LOCAL TIME ZONE` | `time:Civil` | As `TIMESTAMP WITH TIME ZONE`, in the time zone of the session, which is the JVM default time zone. |
    | | `string` | The driver's string form, with the session time zone as a region name; for example `2021-02-03 10:20:30.25 Asia/Colombo`. |
    | | `time:Utc`, `int` | As for `TIMESTAMP WITH TIME ZONE`. |
    | `INTERVAL YEAR TO MONTH` | `oracledb:IntervalYearToMonth` | `sign` `-1` for a negative interval and `1` otherwise, and `years` and `months` of the absolute value. |
    | | `string` | The driver's string form `[-]<years>-<months>`; for example `-2-3`. |
    | `INTERVAL DAY TO SECOND` | `oracledb:IntervalDayToSecond` | `sign`, and `days`, `hours`, `minutes` and `seconds` of the absolute value, `seconds` with its fractional part. |
    | | `string` | The driver's string form `[-]<days> <hours>:<minutes>:<seconds>`; for example `2 2:1:1.5`. |
    | `BINARY_FLOAT`, `BINARY_DOUBLE` | `float` | The value; a `BINARY_FLOAT` value is widened from 32 bits. |
    | | `string`, `decimal` | The driver's string form, and the value as a `decimal`. |

    A target record type is recognised as an interval record by its module and name ([SQL §17.3](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#173-fixed-behaviour)). A record target of an interval column that is not the interval record of the column's type, including a record type of another module with the same name, results in an `sql:TypeMismatchError`. An `int` target of an interval column results in an `sql:DatabaseError`.

### 7.3. Oracle column types

The driver reports the following JDBC types for Oracle column types; the conversion of each is the [SQL §7.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#76-column-conversion) row of that JDBC type with the changes of [§7.2](#72-result-conversion), and the default type of a column of an open record is the [SQL §7.7](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#77-unmatched-columns) row.

| Oracle type | JDBC type | Notes |
|---|---|---|
| `NUMBER`, `NUMBER(p,s)`, `INTEGER`, `FLOAT(n)` | `NUMERIC` | Read as `decimal` by default; `int` and `float` targets as [§7.2](#72-result-conversion) rules 2.1 and 2.7 state. |
| `BINARY_FLOAT`, `BINARY_DOUBLE` | vendor-specific | [§7.2](#72-result-conversion) rule 3. |
| `CHAR`, `VARCHAR2`, `NCHAR`, `NVARCHAR2`, `LONG` | `CHAR`, `VARCHAR`, `NCHAR`, `NVARCHAR`, `LONGVARCHAR` | |
| `CLOB`, `NCLOB` | `CLOB`, `NCLOB` | |
| `RAW`, `LONG RAW` | `VARBINARY`, `LONGVARBINARY` | |
| `BLOB` | `BLOB` | |
| `DATE` | `TIMESTAMP` | The date and the time of day, with no fractional seconds; for example the `string` form `2021-02-03 10:20:30.0`. |
| `TIMESTAMP(p)` | `TIMESTAMP` | Fractional seconds are kept, up to nine digits. |
| `TIMESTAMP WITH TIME ZONE`, `TIMESTAMP WITH LOCAL TIME ZONE` | vendor-specific | [§7.2](#72-result-conversion) rule 3. |
| `INTERVAL YEAR TO MONTH`, `INTERVAL DAY TO SECOND` | vendor-specific | [§7.2](#72-result-conversion) rule 3. |
| `BOOLEAN` | `BOOLEAN` | Oracle Database 23ai and later. |
| `ROWID` | `ROWID` | A `byte[]` target receives the bytes of the row ID's character form. |
| `XMLTYPE` | `SQLXML` | Read as `xml` by default. A `string` target results in an `sql:TypeMismatchError`. |
| Object types | `STRUCT` | [§7.2](#72-result-conversion) rule 2.4. Read as `record {}` by default, which results in an `sql:FieldMismatchError` for an object with attributes ([SQL §7.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#76-column-conversion) rule 4). |
| `VARRAY` and nested table types | `ARRAY` | [§7.2](#72-result-conversion) rule 2.5. |

The JDBC type reported for an Oracle type is driver-defined; the table states it for the Oracle JDBC driver 23.

### 7.4. Errors

| Condition | Error |
|---|---|
| An interval column into a record target that is not its interval record | `sql:TypeMismatchError` |
| An interval column into an `int` target | `sql:DatabaseError` |
| A `NUMBER` value whose integer part is outside the 64-bit range into an `int` target | `sql:TypeMismatchError` |
| A collection into an array target its elements cannot be converted to | `sql:UnsupportedTypeError` |
| An `XMLTYPE` value without the Oracle XML JARs | `sql:DataError` |
| Any other failure | As specified in [SQL §7.8](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#78-errors) |

These errors are delivered as [SQL §7.8](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#78-errors) states.

### 7.5. Example: Oracle column types

```ballerina
import ballerina/sql;
import ballerinax/oracledb;

type Plan record {|
    int id;
    oracledb:IntervalYearToMonth duration;
    string[] tags;
|};

# Reads the plan with the given ID.
function getPlan(oracledb:Client db, int id) returns Plan|sql:Error {
    return db->queryRow(`SELECT id, duration, tags FROM plans WHERE id = ${id}`);
}
```

For a table with `id NUMBER`, `duration INTERVAL YEAR(3) TO MONTH` and `tags` of a `VARRAY` type of `VARCHAR2`, a row `(7, INTERVAL '2-2' YEAR TO MONTH, tag_list('a', 'b'))` maps to `{id: 7, duration: {sign: 1, years: 2, months: 2}, tags: ["a", "b"]}` ([§7.2](#72-result-conversion) rules 2.1, 2.5 and 3).

## 8. Stored procedure calls

### 8.1. Description

Procedures and functions are called as specified in [SQL §12](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#12-stored-procedure-calls). This section states the Oracle-specific outcomes and the connector's OUT parameter classes.

### 8.2. Behaviour

1. A stored function called in a procedure form of [SQL §12.3](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#123-call-execution), such as `` `CALL name(...)` ``, fails with a database error, and `call` returns an `sql:DatabaseError`; it is called in the function form `` `{${ret} = call name(...)}` ``.
2. `sql:CursorOutParameter` is supported for a `SYS_REFCURSOR` parameter ([SQL §12.8](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#128-cursor-parameters)). The rows of its stream are converted by the connector's result conversion ([§7.2](#72-result-conversion) rule 1); for example, a `NUMBER` column into an `int` field is converted as rule 2.1 of [§7.2](#72-result-conversion) states.
3. Result sets that a procedure returns with `DBMS_SQL.RETURN_RESULT` are not returned: after `call`, `queryResult` is `()`.
4. An `sql:InOutParameter` whose IN value is an interval record is bound as an Oracle interval value and registered as the Oracle interval type ([§6.3](#63-interval-values) rule 4). Its `get` method converts the value as the interval OUT parameter class of the same type ([§8.3](#83-out-parameter-classes)).
5. An `sql:InOutParameter` whose IN value is an `oracledb:ObjectTypeValue`, `oracledb:VarrayValue` or `oracledb:NestedTableValue` makes `call` return an `sql:DataError` ([SQL §12.5](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#125-out-and-inout-parameter-registration)), and the statement is not executed.
6. The registration of the other OUT and INOUT parameters and the conversion of their values are those of [SQL §12.5](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#125-out-and-inout-parameter-registration) and [SQL §12.7](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#127-out-parameter-type-mapping), with the connector's result conversion ([§7.2](#72-result-conversion)), and the OUT parameter classes of [§8.3](#83-out-parameter-classes).

### 8.3. OUT parameter classes

| Class | Registered as | Target types of `get` |
|---|---|---|
| `oracledb:ObjectOutParameter` | `STRUCT`, with the Oracle object type named by its `typeName` field in upper case | A record type: the object converted as [§7.2](#72-result-conversion) rule 2.4 states. Any other target results in an `sql:TypeMismatchError`. |
| `oracledb:XmlOutParameter` | `SQLXML` | `xml`. |
| `oracledb:IntervalYearToMonthOutParameter` | `INTERVAL YEAR TO MONTH` | `oracledb:IntervalYearToMonth` and `string`, converted as [§7.2](#72-result-conversion) rule 3 states. Another record type results in an `sql:TypeMismatchError`, and any other target in an `sql:UnsupportedTypeError`. |
| `oracledb:IntervalDayToSecondOutParameter` | `INTERVAL DAY TO SECOND` | `oracledb:IntervalDayToSecond`, as for `oracledb:IntervalYearToMonthOutParameter`. |

1. An `oracledb:ObjectOutParameter` whose `typeName` is empty or contains only white space makes `call` return an `sql:DataError`, and the statement is not executed.
2. The `get` method of each class follows [SQL §12.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#126-reading-out-and-inout-parameters).

### 8.4. Compile-time validation

The compiler plugin checks calls to the `get` method of the OUT parameter classes of this module with one argument:

| Code | OUT parameter classes | Condition | Kind |
|---|---|---|---|
| `ORACLEDB_201` | `IntervalYearToMonthOutParameter`, `IntervalDayToSecondOutParameter` | The argument is a type whose referred type is not a record, object or `string` type. | error |
| `ORACLEDB_201` | `IntervalYearToMonthOutParameter`, `IntervalDayToSecondOutParameter` | The argument is a type whose referred type is an object type, which `get` rejects at run time. | warning |
| `ORACLEDB_202` | `XmlOutParameter` | The argument is a type whose referred type is not `xml`. | error |

A `get` call whose target type is inferred is not checked. [SQL §4.9](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#49-compile-time-validation) rule 2 applies.

### 8.5. Errors

| Condition | Error |
|---|---|
| A function called in the procedure form | `sql:DatabaseError`, returned by `call` |
| An `oracledb:ObjectOutParameter` with an empty `typeName` | `sql:DataError`, returned by `call` |
| An `sql:InOutParameter` whose IN value is an object or collection value | `sql:DataError`, returned by `call` |
| An unsupported target type of the `get` method of a connector OUT parameter class | `sql:TypeMismatchError` or `sql:UnsupportedTypeError`, as [§8.3](#83-out-parameter-classes) states |
| Any other failure | As specified in [SQL §12.10](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#1210-errors) |

### 8.6. Example: Function returning an object

```ballerina
import ballerina/sql;
import ballerinax/oracledb;

type Address record {
    string city;
    int zip;
};

# Calls the function `get_address`, which returns an object of the type `ADDRESS_T`.
function getAddress(oracledb:Client db, int id) returns Address|sql:Error {
    oracledb:ObjectOutParameter result = new ("address_t");
    sql:ProcedureCallResult callResult = check db->call(`{${result} = call get_address(${id})}`);
    Address|sql:Error address = result.get();
    check callResult.close();
    return address;
}
```

`result` is registered as an object of the type `ADDRESS_T` ([§8.3](#83-out-parameter-classes)), and the function's object `address_t('Colombo', 10100)` is read as `{city: "Colombo", zip: 10100}` ([§7.2](#72-result-conversion) rule 2.4). The value is read before the `sql:ProcedureCallResult` is closed ([SQL §12.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#126-reading-out-and-inout-parameters) rule 3).

## 9. Connector contract

### 9.1. Description

This section states how the connector meets the connector obligations of [SQL §17.2](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#172-connector-obligations), and lists the override points of [SQL §17.4](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#174-override-points) that it uses.

### 9.2. Obligations

| [SQL §17.2](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#172-connector-obligations) rule | How the connector meets it |
|---|---|
| 1 | `oracledb:Client` includes `sql:Client` and delegates every operation to the library ([§3.5](#35-operations)). |
| 2 | It gives the URL of [§3.4](#34-connection-url), the user and password, the data source class name of [§3.3](#33-driver), the driver properties of [§4.3](#43-driver-properties) and the pool configuration. |
| 3 | When `connectionPool` is `()`, it gives `sql:getGlobalConnectionPool()`. |
| 4 | Generated keys are requested for both `execute` and `batchExecute`; the connector offers no `sql:GeneratedKeysMode` option ([§3.5](#35-operations) rule 2). |
| 5 | The empty-array check of [SQL §11.2](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#112-behaviour) rule 2 is fixed library behaviour. The connector also keeps its own check: `batchExecute` returns an `sql:ApplicationError` itself, without obtaining a connection, when the array of query templates is empty, and otherwise delegates to the library. |
| 6 | The typed value classes `oracledb:ObjectTypeValue`, `oracledb:VarrayValue` and `oracledb:NestedTableValue` do not have the name of a typed value class of the `sql` library. The OUT parameter classes `oracledb:ObjectOutParameter`, `oracledb:XmlOutParameter`, `oracledb:IntervalYearToMonthOutParameter` and `oracledb:IntervalDayToSecondOutParameter` have names that end with `OutParameter`. The connector defines no INOUT parameter class. |
| 7 | The connector provides no `sql:SchemaClient`. |
| 8 | The override points are listed in [§9.3](#93-override-points). |

### 9.3. Override points

| [SQL §17.4](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#174-override-points) area | Used | Delta |
|---|---|---|
| Binding of basic types, `time` values and arrays | Yes | The [SQL §6.5](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#65-arrays) rows `string?[]`, `int?[]`, `boolean?[]`, `float?[]`, `decimal?[]` and `byte[]?[]`: rejected with `sql:UnsupportedTypeError` ([§6.2](#62-arrays) rule 1). Basic types (including `xml`, [§6.6](#66-other-values) rule 1) and `time` values: no change. |
| Binding of typed values | Yes | The [SQL §6.7](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#67-typed-array-values) rows `sql:VarcharArrayValue`, `sql:IntegerArrayValue`, `sql:BooleanArrayValue`, `sql:FloatArrayValue`, `sql:DecimalArrayValue` and `sql:BinaryArrayValue`: rejected with `sql:UnsupportedTypeError` ([§6.2](#62-arrays) rule 2). Other typed values: no change. |
| Connector-defined typed values | Yes | `oracledb:ObjectTypeValue`, `oracledb:VarrayValue` and `oracledb:NestedTableValue` ([§6.4](#64-object-values), [§6.5](#65-collection-values)). An `sql:InOutParameter` whose IN value is one of them is not registered: `call` returns the `sql:DataError` of [SQL §12.5](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#125-out-and-inout-parameter-registration) (row "Other typed value"). |
| Record parameters | Yes | Interval records are bound as strings ([§6.3](#63-interval-values)); any other record value is rejected with `sql:UnsupportedTypeError` instead of the `sql:DataError` of [SQL §6.2](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#62-binding-procedure) rule 2.4. This delta is kept until the next major version ([§13](#13-planned-changes)). |
| Nil parameters | No | |
| OUT parameter registration | Yes | The connector's OUT parameter classes ([§8.3](#83-out-parameter-classes)). |
| Result conversion | Yes | [§7.2](#72-result-conversion). |
| OUT and INOUT values | Yes | [§8.3](#83-out-parameter-classes); interval INOUT values ([§8.2](#82-behaviour) rule 4); other OUT and INOUT values and the rows of cursor parameters as [§7.2](#72-result-conversion). |
| Result iteration | Yes | `oracledb:CustomResultIterator`, which applies the connector's result conversion; its `getNextQueryResult` behaves as [SQL §12.4.2](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#1242-moving-to-the-next-result). |
| Pool properties | Yes | `autoCommit` ([§4.3](#43-driver-properties) rule 3). |
| Metric tags | Yes | [§10.2](#102-metric-tags). |
| Data source | Yes | `OracleDataSource` or `OracleXADataSource` ([§3.3](#33-driver), [§4.4](#44-xa-data-source)). |

## 10. Observability

### 10.1. Description

The pool metrics of [SQL §16](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#16-observability) apply. The connector adds the metric tags of [SQL §16.4](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#164-tags) rule 3.

### 10.2. Metric tags

| Tag | Value | Present |
|---|---|---|
| `db_host` | `host`, as given to the initializer | Always |
| `db_port` | `port` as a decimal integer, as given to the initializer | Always |
| `db_name` | `database` | When `database` is neither `()` nor `""` |

## 11. Change data capture listener

### 11.1. Description

`oracledb:CdcListener` is a `cdc:Listener` that captures row changes of an Oracle database from its redo logs by running the Debezium Oracle connector with the LogMiner adapter. Services and events ([CDC §2.2](https://github.com/ballerina-platform/module-ballerinax-cdc/blob/main/docs/spec/spec.md#22-service)), the listener configuration ([CDC §2.4](https://github.com/ballerina-platform/module-ballerinax-cdc/blob/main/docs/spec/spec.md#24-listener-configuration)), the common options ([CDC §2.5](https://github.com/ballerina-platform/module-ballerinax-cdc/blob/main/docs/spec/spec.md#25-cdc-options)) and the errors ([CDC §3.2](https://github.com/ballerina-platform/module-ballerinax-cdc/blob/main/docs/spec/spec.md#32-errors)) are specified in the [CDC specification](https://github.com/ballerina-platform/module-ballerinax-cdc/blob/main/docs/spec/spec.md); this section specifies the Oracle-specific configuration and validation. The program MUST provide the Debezium Oracle connector and the driver, for example by importing `ballerinax/oracledb.cdc.driver`, and the database MUST run in archive log mode with supplemental logging enabled for the captured tables.

Only the LogMiner adapter is supported, buffered in the connector (`LOGMINER`) or in the database (`LOGMINER_UNBUFFERED`), with the connector's in-memory transaction buffer.

### 11.2. Configuration

The initializer takes the fields of `oracledb:OracleListenerConfiguration` as named arguments. It includes `cdc:ListenerConfiguration` and adds:

| Field | Type | Default | Meaning |
|---|---|---|---|
| `database` | `oracledb:OracleDatabaseConnection` | Required | Database connection, LogMiner settings and capture filters. |
| `options` | `oracledb:OracleOptions` | `{}` | CDC options. |

`oracledb:OracleDatabaseConnection` includes `cdc:DatabaseConnection` (an open record of the `ballerinax/cdc` library). Each field sets the Debezium property named in the last column; a list is joined with `,`. A value is passed to the Debezium property unchanged, apart from the conversion of time values; the meaning of each value, including `0` and negative values, is that of the Debezium property. The fields inherited from `cdc:DatabaseConnection` are:

| Field | Type | Default | Meaning | Debezium property |
|---|---|---|---|---|
| `username` | `string` | Required | Database user. | `database.user` |
| `password` | `string` | Required | Password of the user. | `database.password` |
| `connectTimeout` | `decimal` | absent | Connection timeout, in seconds, converted to milliseconds and truncated towards zero. | `connect.timeout.ms` |
| `tasksMax` | `int` | `1` | Maximum number of connector tasks. | `tasks.max` |
| `secure` | `cdc:SecureDatabaseConnection` | absent | TLS key store and trust store, set as the driver properties of `driverConfig.mtls` ([§11.3](#113-behaviour) rule 1.1). | see [§11.3](#113-behaviour) rule 1.1 |

`oracledb:OracleDatabaseConnection` adds or overrides the following fields:

| Field | Type | Default | Meaning | Debezium property |
|---|---|---|---|---|
| `connectorClass` | `string` | `"io.debezium.connector.oracle.OracleConnector"` | Debezium connector class. | `connector.class` |
| `hostname` | `string` | `"localhost"` | Database host. Not set when `url` is present. | `database.hostname` |
| `port` | `int` | `1521` | Database listener port. Not set when `url` is present. | `database.port` |
| `databaseName` | `string` | Required | Name of the root container (CDB), or of a non-container database. | `database.dbname` |
| `url` | `string` | absent | JDBC URL, for example with a TNS connect descriptor for RAC or `TCPS`. | `database.url` |
| `pdbName` | `string` | absent | Name of the pluggable database to capture, for a multitenant database. | `database.pdb.name` |
| `adapterMode` | `oracledb:AdapterMode` | `LOGMINER` | `LOGMINER` (`"logminer"`) buffers transactions in the connector; `LOGMINER_UNBUFFERED` (`"logminer_unbuffered"`) lets the database buffer them. | `database.connection.adapter` |
| `racNodes` | `string\|string[]` | absent | RAC nodes, as `host:port` or `host:port/SID`. | `rac.nodes` |
| `includedSchemas`, `excludedSchemas` | `string\|string[]` | absent | Regular expressions of the schemas to capture, or not to capture. | `schema.include.list`, `schema.exclude.list` |
| `includedTables`, `excludedTables` | `string\|string[]` | absent | Regular expressions of the tables to capture, or not to capture. | `table.include.list`, `table.exclude.list` |
| `includedColumns`, `excludedColumns` | `string\|string[]` | absent | Regular expressions of the fully qualified names of the columns to capture, or not to capture. | `column.include.list`, `column.exclude.list` |
| `logMinerConfig` | `oracledb:LogMinerConfiguration` | absent | LogMiner settings; see below. | see below |
| `driverConfig` | `oracledb:DriverConfiguration` | absent | Driver settings for TLS and time zones; see below. | see below |

`oracledb:LogMinerConfiguration` is a closed record. Its time values are in seconds and are converted to milliseconds, truncated towards zero.

| Field | Type | Default | Meaning | Debezium property |
|---|---|---|---|---|
| `strategy` | `oracledb:LogMiningStrategy` | `ONLINE_CATALOG` | Data dictionary used for mining: `ONLINE_CATALOG` (`"online_catalog"`), `REDO_LOG_CATALOG` (`"redo_log_catalog"`) or `HYBRID` (`"hybrid"`). `log.mining.include.redo.sql` is set to `true` for `REDO_LOG_CATALOG` and to `false` otherwise. | `log.mining.strategy` |
| `queryFilterMode` | `oracledb:LogMiningQueryFilterMode` | `NONE` | How filters are applied in the mining query: `NONE` (`"none"`), `IN` (`"in"`) or `REGEX` (`"regex"`). | `log.mining.query.filter.mode` |
| `readOnlyHostname` | `string` | absent | Host of a read-only standby to mine from. | `log.mining.readonly.hostname` |
| `flushTableName` | `string` | `"LOG_MINING_FLUSH"` | Name of the flush table. | `log.mining.flush.table.name` |
| `buffer` | `oracledb:LogMinerMemoryBufferConfiguration` | absent | In-memory transaction buffer; see below. When given, `log.mining.buffer.type` is set to `memory`. | `log.mining.buffer.type`, and see below |
| `sessionMaxDuration` | `decimal` | absent | Maximum duration of a mining session. | `log.mining.session.max.ms` |
| `restartConnection` | `boolean` | `false` | Whether the connection is restarted when a mining session ends. | `log.mining.restart.connection` |
| `batch` | `oracledb:LogMinerBatchConfiguration` | absent | Mining window sizes; see below. | see below |
| `sleep` | `oracledb:LogMinerSleepConfiguration` | absent | Sleep times between mining iterations; see below. | see below |
| `archive` | `oracledb:LogMinerArchiveLogConfiguration` | absent | Archive log mining; see below. | see below |
| `transactionRetentionTime` | `decimal` | absent | Time a transaction is kept in the buffer. | `log.mining.transaction.retention.ms` |
| `maxWindowTime` | `decimal` | absent | Maximum mining window duration. | `log.mining.window.max.ms` |
| `includedUsernames`, `excludedUsernames` | `string\|string[]` | absent | Database users whose changes are captured, or not captured. | `log.mining.username.include.list`, `log.mining.username.exclude.list` |
| `includedClientIds`, `excludedClientIds` | `string\|string[]` | absent | Client identifiers whose changes are captured, or not captured. | `log.mining.clientid.include.list`, `log.mining.clientid.exclude.list` |
| `scnGapDetectionMinSize` | `int` | `1000000` | Minimum SCN gap considered by gap detection. | `log.mining.scn.gap.detection.gap.size.min` |
| `scnGapDetectionMaxInterval` | `decimal` | `20` | Maximum time interval considered by gap detection. | `log.mining.scn.gap.detection.time.interval.max.ms` |

The records of the fields `buffer`, `batch`, `sleep` and `archive` are closed records with the following fields. Their time values are in seconds; a list is joined with `,`.

| Record | Field | Type | Default | Meaning | Debezium property |
|---|---|---|---|---|---|
| `oracledb:LogMinerMemoryBufferConfiguration` | `trackRsId` | `boolean` | `true` | Whether the record set ID of each redo record is tracked. | `log.mining.buffer.track.rs_id` |
| | `transactionEventsThreshold` | `int` | absent | Maximum number of events buffered for one transaction. | `log.mining.buffer.transaction.events.threshold` |
| `oracledb:LogMinerBatchConfiguration` | `minSize` | `int` | `1000` | Minimum mining window size, in SCNs. | `log.mining.batch.size.min` |
| | `maxSize` | `int` | `100000` | Maximum mining window size, in SCNs. | `log.mining.batch.size.max` |
| | `incrementSize` | `int` | `20000` | Step by which the mining window size changes, in SCNs. | `log.mining.batch.size.increment` |
| | `defaultSize` | `int` | `20000` | Initial mining window size, in SCNs. | `log.mining.batch.size.default` |
| `oracledb:LogMinerSleepConfiguration` | `minTime` | `decimal` | `0` | Minimum sleep time between mining iterations. | `log.mining.sleep.time.min.ms` |
| | `maxTime` | `decimal` | `3` | Maximum sleep time between mining iterations. | `log.mining.sleep.time.max.ms` |
| | `defaultTime` | `decimal` | `1` | Initial sleep time between mining iterations. | `log.mining.sleep.time.default.ms` |
| | `incrementTime` | `decimal` | `0.2` | Step by which the sleep time changes. | `log.mining.sleep.time.increment.ms` |
| `oracledb:LogMinerArchiveLogConfiguration` | `logHours` | `int` | absent | Age, in hours, of the archive logs that are mined. | `archive.log.hours` |
| | `destinationName` | `string\|string[]` | absent | Archive log destination used for mining. | `archive.destination.name` |
| | `logOnlyMode` | `boolean` | `false` | Whether only archive logs are mined. | `log.mining.archive.log.only.mode` |
| | `logOnlyScnPollInterval` | `decimal` | `10` | Interval at which the next SCN is polled in archive-log-only mode. | `log.mining.archive.log.only.scn.poll.interval.ms` |

`oracledb:DriverConfiguration` is a closed record whose fields set driver properties of the Debezium connector:

| Field | Type | Default | Meaning | Debezium property |
|---|---|---|---|---|
| `mtls` | `oracledb:DriverSslConfiguration\|string` | absent | A string is the location of an Oracle wallet. An `oracledb:DriverSslConfiguration` sets the key store and trust store properties; see below. | `driver.oracle.net.wallet_location`, or see below |
| `timezoneAsRegion` | `boolean` | absent | Whether the driver sends the session time zone as a region name. | `driver.oracle.jdbc.timezoneAsRegion` |

`oracledb:DriverSslConfiguration` is a closed record with the fields `keyStore` (`oracledb:DriverKeyStore`, absent) and `trustStore` (`oracledb:DriverTrustStore`, absent). `oracledb:DriverKeyStore` and `oracledb:DriverTrustStore` are closed records:

| Field | Type | Default | Meaning | Debezium property (key store / trust store) |
|---|---|---|---|---|
| `path` | `string` | Required | Location of the store file. | `driver.javax.net.ssl.keyStore` / `driver.javax.net.ssl.trustStore` |
| `password` | `string` | Required | Password of the store. | `driver.javax.net.ssl.keyStorePassword` / `driver.javax.net.ssl.trustStorePassword` |
| `storeType` | `oracledb:StoreType` | `JKS` | `JKS` (`"JKS"`) or `PKCS12` (`"PKCS12"`); always set. | `driver.javax.net.ssl.keyStoreType` / `driver.javax.net.ssl.trustStoreType` |

`oracledb:OracleOptions` includes `cdc:Options` and adds:

| Field | Type | Default | Meaning | Debezium property |
|---|---|---|---|---|
| `extendedSnapshot` | `oracledb:OracleExtendedSnapshotConfiguration` | absent | The fields of `cdc:RelationalExtendedSnapshotConfiguration`, and `configurationBased`, an `oracledb:ConfigurationBasedSnapshot` that applies when the snapshot mode is `CONFIGURATION_BASED`; see below. | see below |
| `dataTypeConfig` | `oracledb:OracleDataTypeConfiguration` | absent | The fields of `cdc:DataTypeConfiguration`, and `intervalHandlingMode`: `NUMERIC` (`"numeric"`, the default) or `STRING` (`"string"`). | `interval.handling.mode` |
| `heartbeatConfig` | `cdc:RelationalHeartbeatConfiguration` | absent | Heartbeat settings: `interval` (`decimal`, default `10`), the interval in seconds, converted to milliseconds and truncated towards zero, and `actionQuery` (`string`, absent), a statement executed on each heartbeat. | `heartbeat.interval.ms`, `heartbeat.action.query` |
| `streamingDelay` | `decimal` | absent | Delay in seconds between the end of the snapshot and the start of streaming, converted to milliseconds and truncated towards zero. | `streaming.delay.ms` |
| `queryFetchSize` | `int` | `10000` | Fetch size of the mining queries. | `query.fetch.size` |
| `lobEnabled` | `boolean` | `false` | Whether `CLOB`, `NCLOB`, `BLOB` and `XMLTYPE` values are captured. | `lob.enabled` |
| `unavailableValuePlaceholder` | `string` | `"__debezium_unavailable_value"` | Value given for a LOB column that did not change. | `unavailable.value.placeholder` |
| `snapshotDatabaseErrorsMaxRetries` | `int` | `0` | Number of times a table snapshot is retried after a database error. | `snapshot.database.errors.max.retries` |

`oracledb:ConfigurationBasedSnapshot` is a closed record with the following fields:

| Field | Type | Default | Meaning | Debezium property |
|---|---|---|---|---|
| `includeData` | `boolean` | `false` | Whether the snapshot includes the data of the captured tables. | `snapshot.mode.configuration.based.snapshot.data` |
| `includeSchema` | `boolean` | `false` | Whether the snapshot includes the schema of the captured tables. | `snapshot.mode.configuration.based.snapshot.schema` |
| `startStream` | `boolean` | `false` | Whether streaming starts after the snapshot. | `snapshot.mode.configuration.based.start.stream` |
| `snapshotOnSchemaError` | `boolean` | `false` | Whether a schema snapshot is taken when the schema history is unusable. | `snapshot.mode.configuration.based.snapshot.on.schema.error` |
| `snapshotOnDataError` | `boolean` | `false` | Whether a data snapshot is taken when the stored offsets are unusable. | `snapshot.mode.configuration.based.snapshot.on.data.error` |

### 11.3. Behaviour

1. The initializer validates the configuration first. It accepts `database.secure` as rule 1.1 states, and returns a `cdc:Error`, and no listener is created, when one of rules 1.2 to 1.4 holds:
    1. `database.secure`: its `keyStore` and `trustStore` set the driver key store and trust store properties of `oracledb:DriverSslConfiguration` ([§11.2](#112-configuration)). Its `sslMode`, and which value takes effect when `driverConfig.mtls` sets the same property, are _unspecified_;
    2. both fields of a pair are present: `includedSchemas` and `excludedSchemas`, `includedTables` and `excludedTables`, `includedColumns` and `excludedColumns`, and in `logMinerConfig`, `includedUsernames` and `excludedUsernames`, or `includedClientIds` and `excludedClientIds`;
    3. `logMinerConfig` is present, its `strategy` is `HYBRID`, and `options.lobEnabled` is `true`;
    4. `options.snapshotMode`, `options.extendedSnapshot.lockingMode` or `options.extendedSnapshot.queryMode` is `cdc:CUSTOM`.
2. When `adapterMode` is `LOGMINER_UNBUFFERED` and `logMinerConfig.buffer` is present, the initializer logs a warning, and the buffer settings are set but have no effect. This becomes a `cdc:Error` in the next major version ([§13](#13-planned-changes)).
3. The initializer then converts the configuration to Debezium properties: first the properties of the `cdc` library for the common configuration, then the Oracle properties of [§11.2](#112-configuration), then the fields of `options` that are not declared by `oracledb:OracleOptions`. An Oracle property replaces a common property with the same name. A field of `options` that `oracledb:OracleOptions` does not declare and that has the name of a property set from a declared field replaces that property, and the initializer logs a warning for each such field ([§12](#12-security-considerations)). A field of `options` that `oracledb:OracleOptions` does not declare is set as its string form when it is a `string`, `int`, `boolean`, `decimal` or `float`; a field of any other type is not set, and an error is logged.
4. When `url` is present, `database.hostname` and `database.port` are not set from their fields; a field of `options` with one of these names is still set as rule 3 states. `database.dbname`, `database.pdb.name` and `rac.nodes` are still set from their fields.
5. A property of a record field that is absent is not set, and the Debezium default applies. When `logMinerConfig` is given, the properties of all its fields with defaults are set, including those left at their defaults; the same holds for `buffer`, `batch`, `sleep`, `archive`, `configurationBased` and `dataTypeConfig`. The `options` fields `queryFetchSize`, `lobEnabled`, `unavailableValuePlaceholder` and `snapshotDatabaseErrorsMaxRetries` are always set.
6. `attach`, `detach`, `start`, `gracefulStop` and `immediateStop` behave as the `cdc:Listener` of [CDC §2.1](https://github.com/ballerina-platform/module-ballerinax-cdc/blob/main/docs/spec/spec.md#21-listener); the misuse errors are those of [CDC §3.2.2](https://github.com/ballerina-platform/module-ballerinax-cdc/blob/main/docs/spec/spec.md#322-operation-not-permitted-error).

#### 11.3.1. Example: Capturing one table of a pluggable database

```ballerina
import ballerina/log;
import ballerinax/cdc;
import ballerinax/oracledb;
import ballerinax/oracledb.cdc.driver as _;

listener oracledb:CdcListener orders = new (database = {
    username: "c##dbzuser",
    password: "secret",
    databaseName: "FREE",
    pdbName: "FREEPDB1",
    includedTables: "SCOTT\\.ORDERS",
    logMinerConfig: {strategy: oracledb:REDO_LOG_CATALOG}
});

service cdc:Service on orders {
    # Logs each inserted order.
    remote function onCreate(record {} after, string tableName) returns error? {
        log:printInfo("order created", 'table = tableName, row = after);
    }
}
```

The listener sets `database.dbname` to `FREE`, `database.pdb.name` to `FREEPDB1`, `table.include.list` to `SCOTT\.ORDERS`, `log.mining.strategy` to `redo_log_catalog` and `log.mining.include.redo.sql` to `true`, and the other `logMinerConfig` fields that have defaults to those defaults ([§11.2](#112-configuration), [§11.3](#113-behaviour) rules 3 and 5).

### 11.4. Errors

| Condition | Error |
|---|---|
| A configuration rejected by [§11.3](#113-behaviour) rule 1 | `cdc:Error`, returned by the initializer |
| A configuration that the Debezium Oracle connector rejects, a database that cannot be connected to, or a database that cannot be mined, when detected while the connector starts | `cdc:Error`, returned by `start` |

The error messages are _unspecified_.

### 11.5. Interactions

- The listener does not use the `oracledb:Client`, its options or its pools. Its TLS settings are given by `driverConfig` or `cdc:DatabaseConnection.secure`, not by `oracledb:SecureSocket`.
- With `LOGMINER_UNBUFFERED`, the database buffers transactions, so `logMinerConfig.buffer` has no effect ([§11.3](#113-behaviour) rule 2).

## 12. Security considerations

1. The security considerations of [SQL §18](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#18-security-considerations) apply. `user` and `password` are not part of the pool key ([§3.4](#34-connection-url)), so clients with different credentials and equal `host`, `port`, `database` and `options` have equal pool keys; [SQL §4.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#46-pool-selection) rule 6 and [SQL §18](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#18-security-considerations) rule 2 state the outcome.
2. `host` and `database` are placed in the connect descriptor without escaping, and they select the server and the service, so they MUST be trusted input ([§3.4](#34-connection-url) rule 4). A value containing descriptor syntax characters is rejected, so it cannot add connect descriptor parameters ([§3.4](#34-connection-url) rule 5). `properties` can set any connection property that [§4.3](#43-driver-properties) rule 6 does not ignore, including TLS properties when `ssl` is absent, so it MUST also be trusted input.
3. Without `ssl`, the connection uses `TCP` and is not encrypted by TLS. The database can enforce Oracle native network encryption, which encrypts the connection without TLS; the connector does not configure it. TLS is used only when `ssl` is configured, the minimum-configuration convention of Ballerina clients. With `ssl`, the server certificate is verified against `cert`; without `cert`, against the trust store that a `properties` entry `javax.net.ssl.trustStore` names, or else the JVM trust store. A `properties` entry `oracle.net.wallet_location` replaces each of these with the trust store of the wallet. The connector does not request that the server's distinguished name be matched against `host` ([§5.3](#53-behaviour) rule 5), so a certificate issued for another server by a trusted authority may be accepted for `host`. A `cert` trust store that holds only the certificates of the database servers limits the accepted certificates to those servers. An option for host-name verification, on by default, is planned for the next major version ([§13](#13-planned-changes)).
4. The key store and trust store passwords, and `password`, are passed to the driver as data source properties; they do not appear in the metric tags ([§10.2](#102-metric-tags)), but `host` and `database` do.
5. With `autoCommit` `false`, changes made outside a transaction are lost without an error ([§4.7](#47-interactions)).
6. When `user` is not given, the client tries to log in as `sys`, an Oracle administrative account, which the database rejects without an administrative role ([§3.2](#32-configuration)). A program gives a `user` that has only the privileges the program needs.
7. The CDC listener reads every change of the captured tables from the redo logs, which requires LogMiner privileges on the whole database; its offsets and schema history are stored as configured in [CDC §2.4.1](https://github.com/ballerina-platform/module-ballerinax-cdc/blob/main/docs/spec/spec.md#241-offset-storage) and [CDC §2.4.2](https://github.com/ballerina-platform/module-ballerinax-cdc/blob/main/docs/spec/spec.md#242-schema-history-storage), by default in local files. Its key store, trust store and wallet passwords are Debezium properties.
8. A field of the CDC listener's `options` that `oracledb:OracleOptions` does not declare is passed as a Debezium property without validation, and replaces a property that a declared field sets, such as `database.hostname`, a table filter or a TLS property, with a warning at initialization ([§11.3](#113-behaviour) rule 3); such a field is not checked by [§11.3](#113-behaviour) rule 1. Setting these properties only through the declared fields avoids this; such a collision is rejected in the next major version ([§13](#13-planned-changes)).

## 13. Planned changes

This section is informative. It lists behaviour changes planned for the next major version; the rest of this specification describes the behaviour of the current major version. Where a release behaves differently, the difference is a bug in that release, tracked in [ballerina-library#9985](https://github.com/ballerina-platform/ballerina-library/issues/9985).

| Change | Affected rule | Current behaviour | Planned behaviour | How to keep the current behaviour |
|---|---|---|---|---|
| Negative timeouts | [§4.2](#42-configuration), [§4.6](#46-errors) | Each field gives a negative value its own meaning, with a warning at initialization. | The initializer returns an `sql:ApplicationError` for a negative `connectTimeout`, `socketTimeout` or `loginTimeout`. | Leave `socketTimeout` and `loginTimeout` absent instead of negative; leave `connectTimeout` at its default or give the driver default explicitly. |
| Host-name verification under `TCPS` | [§5.2](#52-configuration), [§5.3](#53-behaviour) rule 5 | `oracledb:SecureSocket` has no field for host-name verification, and the connector sets no property that requests a match of the server's distinguished name against `host`. | `oracledb:SecureSocket` has a field `verifyHostname` (`boolean`, default `true`) that sets the connection property `oracle.net.ssl_server_dn_match`, so the client fails to connect unless the server certificate matches `host`. The connector leaves `oracle.net.ssl_allow_weak_dn_match` at its default, `false`, so a certificate that matches only the service name is not accepted. | Give `verifyHostname: false`. |
| Error types of unbindable records and SQL arrays | [§6.2](#62-arrays), [§6.3](#63-interval-values), [§6.7](#67-errors) | A record that is not an interval record or a `time` record: `sql:UnsupportedTypeError`; the typed arrays of [§6.2](#62-arrays) rule 3 and `sql:ArrayValue`: `sql:DatabaseError`. | The core types: `sql:DataError` for such a record ([SQL §6.2](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#62-binding-procedure) rule 2.4), and `sql:UnsupportedTypeError` for every SQL array. | Handle `sql:Error`, which covers both. |
| `NUMBER` with a fraction into `int` | [§7.2](#72-result-conversion) rule 2.1 | The fraction is dropped. | A value with a fraction results in an `sql:TypeMismatchError`. | Read into `decimal`, or truncate in SQL with `TRUNC`. |
| Numeric attributes and elements into `boolean` | [§7.2](#72-result-conversion) rules 2.4 and 2.5 | `true` for `1`, `false` for every other value. | `true` for `1`, `false` for `0`, and an error for other values. | Read into `int` and compare with `1`. |
| `string` form of `TIMESTAMP WITH TIME ZONE` | [§7.2](#72-result-conversion) rule 3 | The driver's string form, such as `2021-02-03 10:20:30.25 +5:30`. | The ISO 8601 form of the [SQL §7.6](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md#76-column-conversion) row `TIMESTAMP_WITH_TIMEZONE`, such as `2021-02-03T10:20:30.250+05:30`. | Format the value in SQL with `TO_CHAR`. |
| Object targets of interval OUT parameters | [§8.4](#84-compile-time-validation) | `ORACLEDB_201` is a warning for an object type target. | `ORACLEDB_201` is an error for every target other than a record or `string` type. | None; use the interval record or `string`. |
| `LOGMINER_UNBUFFERED` with `buffer` | [§11.3](#113-behaviour) rule 2 | A warning; the buffer settings have no effect. | The initializer returns a `cdc:Error`. | Remove `logMinerConfig.buffer`. |
| Extra CDC `options` that collide with declared fields | [§11.3](#113-behaviour) rule 3 | The extra field replaces the property, with a warning. | The initializer returns a `cdc:Error`. | None; set the property through the declared field. |

## References

- [SQL specification](https://github.com/ballerina-platform/module-ballerina-sql/blob/master/docs/spec/spec.md)
- [CDC specification](https://github.com/ballerina-platform/module-ballerinax-cdc/blob/main/docs/spec/spec.md)
- [Oracle JDBC developer's guide](https://docs.oracle.com/en/database/oracle/oracle-database/23/jjdbc/)
- [Debezium connector for Oracle](https://debezium.io/documentation/reference/stable/connectors/oracle.html)
- [RFC 2119: Key words for use in RFCs to Indicate Requirement Levels](https://www.rfc-editor.org/rfc/rfc2119)
- [RFC 8174: Ambiguity of Uppercase vs Lowercase in RFC 2119 Key Words](https://www.rfc-editor.org/rfc/rfc8174)
