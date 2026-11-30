/*
 * Copyright (c) 2026, WSO2 LLC. (http://www.wso2.com).
 *
 * WSO2 LLC. licenses this file to you under the Apache License,
 * Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package io.ballerina.stdlib.oracledb.utils;

import io.ballerina.runtime.api.creators.ValueCreator;
import io.ballerina.runtime.api.utils.StringUtils;
import io.ballerina.runtime.api.values.BMap;
import io.ballerina.runtime.api.values.BString;
import io.ballerina.stdlib.oracledb.Constants;
import oracle.jdbc.OracleConnection;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Properties;

/**
 * Tests for {@link Utils}.
 */
public class UtilsTest {

    @Test
    public void testSslStoreTypeProperties() {
        BMap<BString, Object> secureSocket = ValueCreator.createMapValue();
        secureSocket.put(Constants.SecureSocket.KEYSTORE, store("client.jks", "keyPassword"));
        secureSocket.put(Constants.SecureSocket.TRUSTSTORE, store("trust.p12", "trustPassword"));
        BMap<BString, Object> clientOptions = ValueCreator.createMapValue();
        clientOptions.put(Constants.Options.SSL, secureSocket);

        Properties connProperties = (Properties) Utils.generateOptionsMap(clientOptions)
                .get(Constants.DatabaseProps.CONN_PROPERTIES);

        Assert.assertEquals(connProperties.get(OracleConnection.CONNECTION_PROPERTY_THIN_JAVAX_NET_SSL_KEYSTORETYPE),
                "JKS");
        Assert.assertEquals(
                connProperties.get(OracleConnection.CONNECTION_PROPERTY_THIN_JAVAX_NET_SSL_TRUSTSTORETYPE), "PKCS12");
    }

    private static BMap<BString, Object> store(String path, String password) {
        BMap<BString, Object> store = ValueCreator.createMapValue();
        store.put(Constants.SecureSocket.CryptoKeyStoreRecord.PATH_FIELD, StringUtils.fromString(path));
        store.put(Constants.SecureSocket.CryptoKeyStoreRecord.PASSWORD_FIELD, StringUtils.fromString(password));
        return store;
    }
}
