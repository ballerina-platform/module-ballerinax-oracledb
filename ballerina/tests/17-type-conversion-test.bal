// Copyright (c) 2026, WSO2 LLC. (https://www.wso2.com).
//
// WSO2 LLC. licenses this file to you under the Apache License,
// Version 2.0 (the "License"); you may not use this file except
// in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing,
// software distributed under the License is distributed on an
// "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
// KIND, either express or implied. See the License for the
// specific language governing permissions and limitations
// under the License.

import ballerina/sql;
import ballerina/test;
import ballerina/time;

type NumberIntRecord record {|
    int VALUE;
|};

@test:Config {
    groups: ["type-conversion"]
}
isolated function selectNumberIntoInt() returns error? {
    Client oracledbClient = check new (HOST, USER, PASSWORD, DATABASE, PORT);
    int aboveInt32 = check oracledbClient->queryRow(`SELECT 3000000000 FROM dual`);
    int maxInt = check oracledbClient->queryRow(`SELECT 9223372036854775807 FROM dual`);
    int positiveFraction = check oracledbClient->queryRow(`SELECT 12.7 FROM dual`);
    int negativeFraction = check oracledbClient->queryRow(`SELECT -12.7 FROM dual`);
    NumberIntRecord numberRecord = check oracledbClient->queryRow(`SELECT 3000000000 AS VALUE FROM dual`);
    int|sql:Error outOfRange = oracledbClient->queryRow(`SELECT 1e25 FROM dual`);
    check oracledbClient.close();

    test:assertEquals(aboveInt32, 3000000000);
    test:assertEquals(maxInt, 9223372036854775807);
    test:assertEquals(positiveFraction, 12);
    test:assertEquals(negativeFraction, -12);
    test:assertEquals(numberRecord.VALUE, 3000000000);
    if outOfRange is sql:TypeMismatchError {
        test:assertTrue(outOfRange.message().includes("out of the range"), outOfRange.message());
    } else {
        test:assertFail("Expected sql:TypeMismatchError for a NUMBER out of the int range.");
    }
}

@test:Config {
    groups: ["type-conversion"]
}
isolated function selectNumberIntoString() returns error? {
    Client oracledbClient = check new (HOST, USER, PASSWORD, DATABASE, PORT);
    string small = check oracledbClient->queryRow(`SELECT 0.0000001 FROM dual`);
    string large = check oracledbClient->queryRow(`SELECT 1e25 FROM dual`);
    check oracledbClient.close();

    test:assertEquals(small, "0.0000001");
    test:assertEquals(large, "10000000000000000000000000");
}

@test:Config {
    groups: ["type-conversion"]
}
isolated function selectZonedTimestampIntoInt() returns error? {
    Client oracledbClient = check new (HOST, USER, PASSWORD, DATABASE, PORT);
    int zoned = check oracledbClient->queryRow(
        `SELECT TIMESTAMP '2021-02-03 10:20:30.25 +05:30' FROM dual`);
    int localZoned = check oracledbClient->queryRow(
        `SELECT CAST(TIMESTAMP '2021-02-03 10:20:30.25 +05:30' AS TIMESTAMP WITH LOCAL TIME ZONE) FROM dual`);
    int? nullZoned = check oracledbClient->queryRow(
        `SELECT CAST(NULL AS TIMESTAMP WITH TIME ZONE) FROM dual`);
    check oracledbClient.close();

    test:assertEquals(zoned, 1612327830250);
    test:assertEquals(localZoned, 1612327830250);
    test:assertEquals(nullZoned, ());
}

@test:Config {
    groups: ["type-conversion"]
}
isolated function selectZonedTimestampIntoCivil() returns error? {
    Client oracledbClient = check new (HOST, USER, PASSWORD, DATABASE, PORT);
    time:Civil zoned = check oracledbClient->queryRow(
        `SELECT TIMESTAMP '2021-02-03 10:20:30.25 +05:30' FROM dual`);
    check oracledbClient.close();

    time:Civil expected = {
        year: 2021,
        month: 2,
        day: 3,
        hour: 10,
        minute: 20,
        second: 30.25,
        utcOffset: {hours: 5, minutes: 30},
        timeAbbrev: "+05:30"
    };
    test:assertEquals(zoned, expected);
}

@test:Config {
    groups: ["type-conversion"]
}
isolated function selectIntervalOutParameterIntoString() returns error? {
    Client oracledbClient = check new (HOST, USER, PASSWORD, DATABASE, PORT);
    IntervalYearToMonthOutParameter yearToMonth = new;
    IntervalDayToSecondOutParameter dayToSecond = new;
    sql:ProcedureCallResult result = check oracledbClient->call(
        `BEGIN ${yearToMonth} := INTERVAL '-2-3' YEAR TO MONTH; ${dayToSecond} := INTERVAL '2 2:1:1.5' DAY TO SECOND; END;`);
    string yearToMonthValue = check yearToMonth.get(string);
    string dayToSecondValue = check dayToSecond.get(string);
    int|sql:Error intValue = yearToMonth.get(int);
    check result.close();
    check oracledbClient.close();

    test:assertEquals(yearToMonthValue, "-2-3");
    test:assertEquals(dayToSecondValue, "2 2:1:1.5");
    test:assertTrue(intValue is sql:UnsupportedTypeError);
}

type MixedAttributes record {|
    int FLAG;
    string RAW_HEX;
    string DATE_VALUE;
    string CIVIL_VALUE;
    string UTC_VALUE;
    string ZONED_VALUE;
|};

@test:Config {
    groups: ["type-conversion"]
}
isolated function insertObjectTypeWithBooleanBinaryAndTimeAttributes() returns error? {
    time:Date date = {year: 2021, month: 2, day: 3};
    time:Civil civil = {year: 2021, month: 2, day: 3, hour: 10, minute: 20, second: 30.25};
    time:Utc utc = [1612327830, 0.5];
    time:Civil zonedCivil = {
        year: 2021,
        month: 2,
        day: 3,
        hour: 10,
        minute: 20,
        second: 30.25,
        utcOffset: {hours: 5, minutes: 30}
    };
    ObjectTypeValue trueValue = new ({
        typename: "mixed_attr_type",
        attributes: [true, <byte[]>[1, 2, 255], date, civil, utc, zonedCivil]
    });
    ObjectTypeValue falseValue = new ({
        typename: "mixed_attr_type",
        attributes: [false, (), (), (), (), ()]
    });
    _ = check executeQuery(`INSERT INTO TestMixedObjectTypeTable(PK, COL_OBJECT) VALUES (1, ${trueValue})`);
    _ = check executeQuery(`INSERT INTO TestMixedObjectTypeTable(PK, COL_OBJECT) VALUES (2, ${falseValue})`);

    Client oracledbClient = check new (HOST, USER, PASSWORD, DATABASE, PORT);
    MixedAttributes stored = check oracledbClient->queryRow(`SELECT t.COL_OBJECT.FLAG_ATTR AS FLAG,
        RAWTOHEX(t.COL_OBJECT.RAW_ATTR) AS RAW_HEX,
        TO_CHAR(t.COL_OBJECT.DATE_ATTR, 'YYYY-MM-DD HH24:MI:SS') AS DATE_VALUE,
        TO_CHAR(t.COL_OBJECT.CIVIL_ATTR, 'YYYY-MM-DD HH24:MI:SS.FF3') AS CIVIL_VALUE,
        TO_CHAR(t.COL_OBJECT.UTC_ATTR, 'YYYY-MM-DD HH24:MI:SS.FF3') AS UTC_VALUE,
        TO_CHAR(t.COL_OBJECT.ZONED_ATTR, 'YYYY-MM-DD HH24:MI:SS.FF3 TZH:TZM') AS ZONED_VALUE
        FROM TestMixedObjectTypeTable t WHERE PK = 1`);
    int falseFlag = check oracledbClient->queryRow(
        `SELECT t.COL_OBJECT.FLAG_ATTR FROM TestMixedObjectTypeTable t WHERE PK = 2`);
    check oracledbClient.close();

    test:assertEquals(stored, {
        FLAG: 1,
        RAW_HEX: "0102FF",
        DATE_VALUE: "2021-02-03 00:00:00",
        CIVIL_VALUE: "2021-02-03 10:20:30.250",
        UTC_VALUE: "2021-02-03 04:50:30.500",
        ZONED_VALUE: "2021-02-03 10:20:30.250 +05:30"
    });
    test:assertEquals(falseFlag, 0);
}

@test:Config {
    groups: ["type-conversion"]
}
isolated function insertObjectTypeWithUtcFromTimeApi() returns error? {
    time:Utc utc = check time:utcFromString("2021-02-03T04:50:30.500Z");
    ObjectTypeValue value = new ({
        typename: "mixed_attr_type",
        attributes: [true, (), (), (), utc, ()]
    });
    _ = check executeQuery(`INSERT INTO TestMixedObjectTypeTable(PK, COL_OBJECT) VALUES (10, ${value})`);

    Client oracledbClient = check new (HOST, USER, PASSWORD, DATABASE, PORT);
    string stored = check oracledbClient->queryRow(`SELECT TO_CHAR(t.COL_OBJECT.UTC_ATTR,
        'YYYY-MM-DD HH24:MI:SS.FF3') FROM TestMixedObjectTypeTable t WHERE PK = 10`);
    check oracledbClient.close();
    test:assertEquals(stored, "2021-02-03 04:50:30.500");
}

@test:Config {
    groups: ["type-conversion"]
}
isolated function insertObjectTypeWithUtcIntoZonedAttribute() returns error? {
    time:Utc utc = [1612327830, 0.5];
    ObjectTypeValue value = new ({
        typename: "mixed_attr_type",
        attributes: [true, (), (), (), (), utc]
    });
    _ = check executeQuery(`INSERT INTO TestMixedObjectTypeTable(PK, COL_OBJECT) VALUES (11, ${value})`);

    Client oracledbClient = check new (HOST, USER, PASSWORD, DATABASE, PORT);
    string stored = check oracledbClient->queryRow(`SELECT TO_CHAR(t.COL_OBJECT.ZONED_ATTR,
        'YYYY-MM-DD HH24:MI:SS.FF3 TZH:TZM') FROM TestMixedObjectTypeTable t WHERE PK = 11`);
    check oracledbClient.close();
    test:assertEquals(stored, "2021-02-03 04:50:30.500 +00:00");
}

@test:Config {
    groups: ["type-conversion"]
}
isolated function insertObjectTypeWithReadonlyTimeAttributes() returns error? {
    readonly & time:Date date = {year: 2021, month: 2, day: 3};
    time:Civil civil = {year: 2021, month: 2, day: 3, hour: 10, minute: 20, second: 30.25};
    ObjectTypeValue value = new ({
        typename: "mixed_attr_type",
        attributes: [true, (), date, civil.cloneReadOnly(), (), ()]
    });
    _ = check executeQuery(`INSERT INTO TestMixedObjectTypeTable(PK, COL_OBJECT) VALUES (12, ${value})`);

    Client oracledbClient = check new (HOST, USER, PASSWORD, DATABASE, PORT);
    record {|string DATE_VALUE; string CIVIL_VALUE;|} stored = check oracledbClient->queryRow(`SELECT
        TO_CHAR(t.COL_OBJECT.DATE_ATTR, 'YYYY-MM-DD HH24:MI:SS') AS DATE_VALUE,
        TO_CHAR(t.COL_OBJECT.CIVIL_ATTR, 'YYYY-MM-DD HH24:MI:SS.FF3') AS CIVIL_VALUE
        FROM TestMixedObjectTypeTable t WHERE PK = 12`);
    check oracledbClient.close();
    test:assertEquals(stored, {DATE_VALUE: "2021-02-03 00:00:00", CIVIL_VALUE: "2021-02-03 10:20:30.250"});
}

@test:Config {
    groups: ["type-conversion"]
}
isolated function insertObjectTypeWithMutableIntDecimalNestedObject() returns error? {
    [int, decimal] pair = [5, 2.5];
    ObjectTypeValue value = new ({typename: "pair_holder_type", attributes: ["x", pair]});
    _ = check executeQuery(`INSERT INTO TestPairObjectTypeTable(PK, COL_OBJECT) VALUES (1, ${value})`);

    Client oracledbClient = check new (HOST, USER, PASSWORD, DATABASE, PORT);
    record {|decimal FIRST_VALUE; decimal SECOND_VALUE;|} stored = check oracledbClient->queryRow(`SELECT
        t.COL_OBJECT.PAIR_ATTR.FIRST_ATTR AS FIRST_VALUE, t.COL_OBJECT.PAIR_ATTR.SECOND_ATTR AS SECOND_VALUE
        FROM TestPairObjectTypeTable t WHERE PK = 1`);
    check oracledbClient.close();
    test:assertEquals(stored, {FIRST_VALUE: 5d, SECOND_VALUE: 2.5d});
}

@test:Config {
    groups: ["type-conversion"]
}
isolated function insertObjectTypeWithInvalidDateAttribute() returns error? {
    time:Date invalidDate = {year: 2021, month: 2, day: 30};
    ObjectTypeValue objectValue = new ({typename: "mixed_attr_type", attributes: [true, (), invalidDate]});
    sql:ExecutionResult|sql:Error result =
        executeQuery(`INSERT INTO TestMixedObjectTypeTable(PK, COL_OBJECT) VALUES (3, ${objectValue})`);
    test:assertTrue(result is sql:ConversionError, "Expected sql:ConversionError for an invalid date attribute.");
}
