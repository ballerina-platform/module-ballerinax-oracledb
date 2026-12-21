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

import ballerina/file;
import ballerina/sql;
import ballerina/test;

// Each case gives a driver property a value that fails the client creation when the driver receives it.
function typedOptionPriorityCases() returns map<[Options, int, string, string]>|error {
    SecureSocket ssl = {
        key: {
            path: check file:getAbsolutePath("./tests/resources/wallets/client-wallet/ballerina-client.p12"),
            password: "password@123"
        },
        cert: {
            path: check file:getAbsolutePath("./tests/resources/wallets/client-wallet/ballerina-server.p12"),
            password: "password"
        }
    };
    return {
        "ssl.key.path": [{ssl}, SSL_PORT, "javax.net.ssl.keyStore", "/no/such/keystore.p12"],
        "ssl.key.password": [{ssl}, SSL_PORT, "javax.net.ssl.keyStorePassword", "invalid"],
        "ssl.cert.path": [{ssl}, SSL_PORT, "javax.net.ssl.trustStore", "/no/such/truststore.p12"],
        "ssl.cert.password": [{ssl}, SSL_PORT, "javax.net.ssl.trustStorePassword", "invalid"]
    };
}

@test:Config {
    groups: ["connection", "properties"],
    dataProvider: typedOptionPriorityCases
}
function testEachTypedOptionPriorityOverProperties(Options options, int port, string name, string value)
        returns error? {
    options.properties = {[name]: value};
    Client oracledbClient = check new (HOST, USER, PASSWORD, DATABASE, port, options);
    check oracledbClient.close();
}

// The same property values without the typed option, which shows that each value does fail the client creation.
function propertyWithoutTypedOptionCases() returns map<[Options, int, string, string]>|error {
    SecureSocket ssl = {
        cert: {
            path: check file:getAbsolutePath("./tests/resources/wallets/client-wallet/ballerina-server.p12"),
            password: "password"
        }
    };
    return {
        "ssl.key.path": [{ssl}, SSL_PORT, "javax.net.ssl.keyStore", "/no/such/keystore.p12"]
    };
}

@test:Config {
    groups: ["connection", "properties"],
    dataProvider: propertyWithoutTypedOptionCases
}
function testEachPropertyWithoutTypedOption(Options options, int port, string name, string value) {
    options.properties = {[name]: value};
    Client|sql:Error oracledbClient = new (HOST, USER, PASSWORD, DATABASE, port, options);
    test:assertTrue(oracledbClient is sql:Error, string `The '${name}' property is not applied.`);
}
