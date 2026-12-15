/*
 *  Copyright (c) 2021, WSO2 Inc. (http://www.wso2.org) All Rights Reserved.
 *
 *  WSO2 Inc. licenses this file to you under the Apache License,
 *  Version 2.0 (the "License"); you may not use this file except
 *  in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *  http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing,
 *  software distributed under the License is distributed on an
 *  "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 *  KIND, either express or implied.  See the License for the
 *  specific language governing permissions and limitations
 *  under the License.
 */

package io.ballerina.stdlib.oracledb.utils;

import io.ballerina.runtime.api.Module;
import io.ballerina.runtime.api.constants.TypeConstants;
import io.ballerina.runtime.api.types.ArrayType;
import io.ballerina.runtime.api.types.Field;
import io.ballerina.runtime.api.types.IntersectableReferenceType;
import io.ballerina.runtime.api.types.IntersectionType;
import io.ballerina.runtime.api.types.StructureType;
import io.ballerina.runtime.api.types.Type;
import io.ballerina.runtime.api.types.TypeTags;
import io.ballerina.runtime.api.utils.TypeUtils;
import io.ballerina.runtime.api.values.BArray;
import io.ballerina.runtime.api.values.BDecimal;
import io.ballerina.runtime.api.values.BMap;
import io.ballerina.runtime.api.values.BString;
import io.ballerina.stdlib.oracledb.Constants;
import io.ballerina.stdlib.sql.exception.ConversionError;
import io.ballerina.stdlib.sql.exception.DataError;
import io.ballerina.stdlib.sql.exception.UnsupportedTypeError;
import io.ballerina.stdlib.time.util.TimeValueHandler;
import oracle.jdbc.OracleStruct;
import oracle.jdbc.OracleTypeMetaData;
import oracle.jdbc.OracleTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Array;
import java.sql.Connection;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Struct;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;


import static io.ballerina.runtime.api.utils.StringUtils.fromString;
import static io.ballerina.stdlib.time.util.Constants.CIVIL_RECORD;
import static io.ballerina.stdlib.time.util.Constants.CIVIL_RECORD_UTC_OFFSET;
import static io.ballerina.stdlib.time.util.Constants.DATE_RECORD;
import static io.ballerina.stdlib.time.util.Constants.DATE_RECORD_DAY;
import static io.ballerina.stdlib.time.util.Constants.DATE_RECORD_MONTH;
import static io.ballerina.stdlib.time.util.Constants.DATE_RECORD_YEAR;
import static io.ballerina.stdlib.time.util.Constants.TIME_OF_DAY_RECORD_HOUR;
import static io.ballerina.stdlib.time.util.Constants.TIME_OF_DAY_RECORD_MINUTE;
import static io.ballerina.stdlib.time.util.Constants.TIME_OF_DAY_RECORD_SECOND;
import static io.ballerina.stdlib.time.util.Constants.ZONE_OFFSET_RECORD_HOUR;
import static io.ballerina.stdlib.time.util.Constants.ZONE_OFFSET_RECORD_MINUTE;
import static io.ballerina.stdlib.time.util.Constants.ZONE_OFFSET_RECORD_SECOND;

/**
 * This class converts ballerina custom types to driver specific objects.
 *
 * @since 0.1.0
 */
public class ConverterUtils {

    private static final String TIME_MODULE_ORG = "ballerina";
    private static final String TIME_MODULE_NAME = "time";

    private ConverterUtils() {}

    /**
     * Convert IntervalYearToMonthValue value to String.
     * @param value Custom IntervalYearToMonthValue value
     * @return String of INTERVAL_YEAR_TO_MONTH
     * @throws DataError error thrown if invalid types are passed
     */
    public static String convertIntervalYearToMonth(Object value)
            throws DataError {
        Map<String, Object> fields = getRecordData(value, Constants.Types.OracleDbTypes.INTERVAL_YEAR_TO_MONTH);

        long years = fields.get(Constants.Types.IntervalYearToMonth.YEARS) == null ? 0L :
                (Long) fields.get(Constants.Types.IntervalYearToMonth.YEARS);
        long months = fields.get(Constants.Types.IntervalYearToMonth.MONTHS) == null ? 0L :
                (Long) fields.get(Constants.Types.IntervalYearToMonth.MONTHS);
        long sign = (Long) fields.get(Constants.Types.IntervalYearToMonth.SIGN);
        long effectiveMonths = (years * 12L) + months;
        years = effectiveMonths / 12L;
        months = effectiveMonths % 12L;
        return sign == -1L ? "-" + years + "-" + months : years + "-" + months;
    }

    /**
     * Convert IntervalDayToSecondValue value to String.
     * @param value Custom IntervalDayToSecond value
     * @return String of INTERVAL_DAY_TO_SECOND
     * @throws DataError error thrown if invalid types are passed
     */
    public static String convertIntervalDayToSecond(Object value)
            throws DataError {
        Map<String, Object> fields = getRecordData(value, Constants.Types.OracleDbTypes.INTERVAL_DAY_TO_SECOND);
        long days = fields.get(Constants.Types.IntervalDayToSecond.DAYS) == null ? 0L :
                (Long) fields.get(Constants.Types.IntervalDayToSecond.DAYS);
        long hours = fields.get(Constants.Types.IntervalDayToSecond.HOURS) == null ? 0L :
                (Long) fields.get(Constants.Types.IntervalDayToSecond.HOURS);
        long minutes = fields.get(Constants.Types.IntervalDayToSecond.MINUTES) == null ? 0L :
                (Long) fields.get(Constants.Types.IntervalDayToSecond.MINUTES);
        double seconds = fields.get(Constants.Types.IntervalDayToSecond.SECONDS) == null ? 0.0d :
                ((BDecimal) fields.get(Constants.Types.IntervalDayToSecond.SECONDS)).floatValue();
        long sign = (Long) fields.get(Constants.Types.IntervalDayToSecond.SIGN);
        BigDecimal effectivePeriod = new BigDecimal(String.valueOf((((((days * 24L) + hours) * 60L) + minutes) * 60L) +
                seconds));
        long onlyLongPeriod = effectivePeriod.longValue();
        days = onlyLongPeriod / (86400L);
        long leftover = onlyLongPeriod % (86400L);
        hours = leftover / (3600L);
        leftover = leftover % (3600L);
        minutes = leftover / 60L;
        leftover = leftover % 60L;
        seconds = leftover + effectivePeriod.subtract(new BigDecimal(onlyLongPeriod)).doubleValue();
        return sign == -1L ? "-" + days + " " + hours + ":" + minutes + ":" + seconds :
                days + " " + hours + ":" + minutes + ":" + seconds;
    }

    /**
     * Convert OracleObjectValue value to oracle.sql.STRUCT.
     * @param value Custom Bfile value
     * @return String of BFILE
     */
    public static Struct convertOracleObject(Connection connection, Object value)
            throws DataError, SQLException {
        Map<String, Object> fields = getRecordData(value, Constants.Types.OracleDbTypes.OBJECT_TYPE);
        String objectTypeName = ((BString) fields.get(Constants.Types.OracleObject.TYPE_NAME))
                .getValue().toUpperCase(Locale.ENGLISH);
        Object[] attributes = (Object[]) fields.get(Constants.Types.OracleObject.ATTRIBUTES);
        try {
            bindUtcAttributes(connection, objectTypeName, attributes);
            return connection.createStruct(objectTypeName, attributes);
        } catch (SQLException e) {
            throw(e);
        } catch (Exception e) {
            // This is to catch NumberFormatException that can be thrown
            throw new ConversionError("The array contains elements of unmappable types.", e);
        }
    }

    /**
     * Convert VArray value to oracle.sql.Array.
     * @param value Custom VArray Value
     * @return sql Array
     * @throws DataError throws error if the parameter types are incorrect
     */
    public static Array convertVarray(Connection connection, Object value)
            throws DataError, SQLException {
        Map<String, Object> fields = getRecordData(value, Constants.Types.OracleDbTypes.VARRAY);
        String name = ((BString) fields.get(Constants.Types.Varray.NAME)).getValue().toUpperCase(Locale.ENGLISH);
        Object varray = fields.get(Constants.Types.Varray.ELEMENTS);
        if (varray instanceof Object[] elements) {
            bindUtcElements(elements);
        }
        return Utils.getOracleConnection(connection).createARRAY(name, varray);
    }

    private static Map<String, Object> getRecordData(Object value, String sqlType)
            throws DataError {
        Type type = TypeUtils.getType(value);
        Map<String, Field> structFields = ((StructureType) type).getFields();
        int fieldCount = structFields.size();
        Iterator<Field> fieldIterator = structFields.values().iterator();
        HashMap<String, Object> structData = new HashMap<>();
        for (int i = 0; i < fieldCount; i++) {
            Field field = fieldIterator.next();
            Object bValue = ((BMap) value).get(fromString(field.getFieldName()));
            int typeTag = TypeUtils.getReferredType(field.getFieldType()).getTag();
            switch (typeTag) {
                case TypeTags.INT_TAG:
                case TypeTags.FLOAT_TAG:
                case TypeTags.STRING_TAG:
                case TypeTags.BOOLEAN_TAG:
                case TypeTags.DECIMAL_TAG:
                case TypeTags.FINITE_TYPE_TAG:
                case TypeTags.UNSIGNED32_INT_TAG:
                    structData.put(field.getFieldName(), bValue);
                    break;
                case TypeTags.ARRAY_TAG:
                    Object arrayData = getArrayData(bValue);
                    structData.put(field.getFieldName(), arrayData);
                    break;
                case TypeTags.RECORD_TYPE_TAG:
                    structData.put(field.getFieldName(), getRecordData(bValue, sqlType));
                    break;
                case TypeTags.UNION_TAG:
                    if (bValue == null) {
                        structData.put(field.getFieldName(), null);
                    } else if (bValue instanceof BArray) {
                        structData.put(field.getFieldName(), getArrayData(bValue));
                    } else if (bValue instanceof BString) {
                        structData.put(field.getFieldName(), bValue);
                    } else {
                        throw Utils.throwInvalidParameterError(value, sqlType);
                    }
                    break;
                default:
                    throw Utils.throwInvalidParameterError(value, sqlType);
            }
        }
        return structData;
    }

    private static Object[] getArrayData(Object bValue) throws DataError {
        String elementType = ((BArray) bValue).getElementType().toString();
        switch (elementType) {
            case TypeConstants.BYTE_TNAME:
                return getByteOnlyArrayData(bValue);
            case io.ballerina.stdlib.sql.Constants.SqlTypes.OPTIONAL_BYTE:
            case io.ballerina.stdlib.sql.Constants.SqlTypes.BYTE_ARRAY_TYPE:
                return getByteArrayData(bValue);
            case io.ballerina.stdlib.sql.Constants.SqlTypes.OPTIONAL_INT:
            case io.ballerina.stdlib.sql.Constants.SqlTypes.INT:
                return getIntArrayData(bValue);
            case io.ballerina.stdlib.sql.Constants.SqlTypes.OPTIONAL_BOOLEAN:
            case io.ballerina.stdlib.sql.Constants.SqlTypes.BOOLEAN_TYPE:
                return getBooleanArrayData(bValue);
            case io.ballerina.stdlib.sql.Constants.SqlTypes.OPTIONAL_FLOAT:
            case io.ballerina.stdlib.sql.Constants.SqlTypes.FLOAT_TYPE:
                return getFloatArrayData(bValue);
            case io.ballerina.stdlib.sql.Constants.SqlTypes.OPTIONAL_DECIMAL:
            case io.ballerina.stdlib.sql.Constants.SqlTypes.DECIMAL_TYPE:
                return getDecimalArrayData(bValue);
            case io.ballerina.stdlib.sql.Constants.SqlTypes.OPTIONAL_STRING:
            case io.ballerina.stdlib.sql.Constants.SqlTypes.STRING:
                return getStringArrayData(bValue);
            case TypeConstants.ANYDATA_TNAME:
            case Constants.Types.BallerinaArrayTypes.OPTIONAL_ANYDATA_TYPE:
                return getAnydataArrayData(bValue);
            default:
                throw new UnsupportedTypeError("Unsupported data type for array specified for struct parameter");
        }
    }

    private static Object[] getByteOnlyArrayData(Object value) {
        return new byte[][]{((BArray) value).getBytes()};
    }

    private static Object[] getByteArrayData(Object value) {
        int arrayLength = ((BArray) value).size();
        Object[] arrayData = new Object[arrayLength];
        BArray array = (BArray) value;
        for (int i = 0; i < arrayLength; i++) {
            Object innerValue = array.get(i);
            if (innerValue == null) {
                arrayData[i] = null;
            } else if (innerValue instanceof BArray) {
                arrayData[i] = ((BArray) innerValue).getBytes();
            }
        }
        return arrayData;
    }

    private static Object[] getIntArrayData(Object value) {
        int arrayLength = ((BArray) value).size();
        Object[] arrayData = new Long[arrayLength];
        BArray array = (BArray) value;
        for (int i = 0; i < arrayLength; i++) {
            Object arrayValue = array.get(i);
            if (arrayValue == null) {
                arrayData[i] = null;
            } else {
                arrayData[i] = array.getInt(i);
            }
        }
        return arrayData;
    }

    private static Object[] getFloatArrayData(Object value) {
        int arrayLength = ((BArray) value).size();
        Object[] arrayData = new Double[arrayLength];
        BArray array = (BArray) value;
        for (int i = 0; i < arrayLength; i++) {
            Object arrayValue = array.get(i);
            if (arrayValue == null) {
                arrayData[i] = null;
            } else {
                arrayData[i] = array.getFloat(i);
            }
        }
        return arrayData;
    }

    private static Object[] getStringArrayData(Object value) {
        int arrayLength = ((BArray) value).size();
        Object[] arrayData = new String[arrayLength];
        BArray array = (BArray) value;
        for (int i = 0; i < arrayLength; i++) {
            Object arrayValue = array.get(i);
            if (arrayValue == null) {
                arrayData[i] = null;
            } else {
                arrayData[i] = array.getBString(i).getValue();
            }
        }
        return arrayData;
    }

    private static Object[] getBooleanArrayData(Object value) {
        int arrayLength = ((BArray) value).size();
        Object[] arrayData = new Boolean[arrayLength];
        BArray array = (BArray) value;
        for (int i = 0; i < arrayLength; i++) {
            Object arrayValue = array.get(i);
            if (arrayValue == null) {
                arrayData[i] = null;
            } else {
                arrayData[i] = array.getBoolean(i);
            }
        }
        return arrayData;
    }

    private static Object[] getDecimalArrayData(Object value) {
        int arrayLength = ((BArray) value).size();
        Object[] arrayData = new BigDecimal[arrayLength];
        BArray array = (BArray) value;
        for (int i = 0; i < arrayLength; i++) {
            Object arrayValue = array.get(i);
            if (arrayValue == null) {
                arrayData[i] = null;
            } else {
                arrayData[i] = ((BDecimal) array.getRefValue(i)).value();
            }
        }
        return arrayData;
    }

    private static Object[] getAnydataArrayData(Object value) throws DataError {
        int arrayLength = ((BArray) value).size();
        Object[] arrayData = new Object[arrayLength];
        for (int i = 0; i < arrayLength; i++) {
            Object element = ((BArray) value).getRefValue(i);
            if (element instanceof Double || element instanceof Long || element == null) {
                arrayData[i] = element;
            } else if (element instanceof Boolean) {
                arrayData[i] = (Boolean) element ? 1L : 0L;
            } else if (element instanceof BString) {
                arrayData[i] = ((BString) element).getValue();
            } else if (element instanceof BDecimal) {
                arrayData[i] = ((BDecimal) element).decimalValue();
            } else if (element instanceof BArray array && isUtc(array)) {
                arrayData[i] = toUtcInstant(array);
            } else if (element instanceof BArray array && isByteArray(array)) {
                arrayData[i] = array.getBytes();
            } else if (element instanceof BArray) {
                arrayData[i] = getAnydataArrayData(element);
            } else if (element instanceof BMap<?, ?> map && isTimeType(map, DATE_RECORD)) {
                arrayData[i] = toDate(map);
            } else if (element instanceof BMap<?, ?> map && isTimeType(map, CIVIL_RECORD)) {
                arrayData[i] = toDateTime(map);
            } else {
                throw new UnsupportedTypeError("The array contains elements of unmappable types.");
            }
        }
        return arrayData;
    }

    private static boolean isUtc(BArray array) {
        // A `time:Utc` from the time APIs has an anonymous tuple type, so it is matched by shape, and it is
        // readonly, which tells it apart from a mutable `[int, decimal]` given for a nested object.
        Type type = TypeUtils.getType(array);
        return type.isReadOnly() && TypeUtils.getImpliedType(type).getTag() == TypeTags.TUPLE_TAG
                && array.size() == 2 && array.get(0) instanceof Long && array.get(1) instanceof BDecimal;
    }

    private static boolean isByteArray(BArray array) {
        return TypeUtils.getImpliedType(TypeUtils.getType(array)) instanceof ArrayType arrayType
                && TypeUtils.getImpliedType(arrayType.getElementType()).getTag() == TypeTags.BYTE_TAG;
    }

    private static boolean isTimeType(Object value, String typeName) {
        Type type = getNonReadonlyType(TypeUtils.getType(value));
        Module module = type.getPackage();
        return typeName.equals(type.getName()) && module != null
                && TIME_MODULE_ORG.equals(module.getOrg()) && TIME_MODULE_NAME.equals(module.getName());
    }

    private static Type getNonReadonlyType(Type type) {
        if (type instanceof IntersectionType intersectionType) {
            for (Type constituentType : intersectionType.getConstituentTypes()) {
                if (TypeUtils.getImpliedType(constituentType).getTag() != TypeTags.READONLY_TAG) {
                    return constituentType;
                }
            }
        }
        if (type instanceof IntersectableReferenceType referenceType) {
            Optional<IntersectionType> intersectionType = referenceType.getIntersectionType();
            if (intersectionType.isPresent()) {
                return getNonReadonlyType(intersectionType.get());
            }
        }
        return type;
    }

    private static void bindUtcAttributes(Connection connection, String typeName, Object[] attributes)
            throws SQLException {
        if (attributes == null || !containsUtc(attributes)) {
            return;
        }
        // The attribute types decide the class: the driver accepts `OffsetDateTime` only for zoned attributes.
        ResultSetMetaData metaData = ((OracleTypeMetaData.Struct) ((OracleStruct) connection
                .createStruct(typeName, new Object[0])).getOracleMetaData()).getMetaData();
        for (int i = 0; i < attributes.length; i++) {
            int sqlType = i < metaData.getColumnCount() ? metaData.getColumnType(i + 1) : Types.OTHER;
            if (attributes[i] instanceof Instant instant) {
                attributes[i] = sqlType == OracleTypes.TIMESTAMPTZ || sqlType == OracleTypes.TIMESTAMPLTZ ?
                        OffsetDateTime.ofInstant(instant, ZoneOffset.UTC) :
                        Timestamp.valueOf(LocalDateTime.ofInstant(instant, ZoneOffset.UTC));
            } else if (attributes[i] instanceof Object[] nested) {
                if (sqlType == Types.STRUCT) {
                    bindUtcAttributes(connection, metaData.getColumnTypeName(i + 1), nested);
                } else {
                    bindUtcElements(nested);
                }
            }
        }
    }

    private static void bindUtcElements(Object[] elements) {
        for (int i = 0; i < elements.length; i++) {
            if (elements[i] instanceof Instant instant) {
                elements[i] = Timestamp.valueOf(LocalDateTime.ofInstant(instant, ZoneOffset.UTC));
            } else if (elements[i] instanceof Object[] nested) {
                bindUtcElements(nested);
            }
        }
    }

    private static boolean containsUtc(Object[] values) {
        for (Object value : values) {
            if (value instanceof Instant || value instanceof Object[] nested && containsUtc(nested)) {
                return true;
            }
        }
        return false;
    }

    private static Instant toUtcInstant(BArray utc) throws ConversionError {
        try {
            return TimeValueHandler.createZonedDateTimeFromUtc(utc).toInstant().truncatedTo(ChronoUnit.MILLIS);
        } catch (DateTimeException | ArithmeticException e) {
            throw new ConversionError("The time:Utc attribute value is not a valid instant: " + e.getMessage(), e);
        }
    }

    private static java.sql.Date toDate(BMap<?, ?> date) throws ConversionError {
        try {
            return java.sql.Date.valueOf(LocalDate.of(getIntField(date, DATE_RECORD_YEAR),
                    getIntField(date, DATE_RECORD_MONTH), getIntField(date, DATE_RECORD_DAY)));
        } catch (DateTimeException | ArithmeticException e) {
            throw new ConversionError("The time:Date attribute value is not a valid date: " + e.getMessage(), e);
        }
    }

    private static Object toDateTime(BMap<?, ?> civil) throws ConversionError {
        try {
            BigDecimal second = civil.get(fromString(TIME_OF_DAY_RECORD_SECOND)) instanceof BDecimal seconds ?
                    seconds.decimalValue() : BigDecimal.ZERO;
            BigDecimal wholeSecond = second.setScale(0, RoundingMode.FLOOR);
            int nanoOfSecond = second.subtract(wholeSecond).movePointRight(9).setScale(0, RoundingMode.HALF_UP)
                    .intValueExact();
            LocalDateTime localDateTime = LocalDateTime.of(getIntField(civil, DATE_RECORD_YEAR),
                    getIntField(civil, DATE_RECORD_MONTH), getIntField(civil, DATE_RECORD_DAY),
                    getIntField(civil, TIME_OF_DAY_RECORD_HOUR), getIntField(civil, TIME_OF_DAY_RECORD_MINUTE),
                    wholeSecond.intValueExact(), 0).plusNanos(nanoOfSecond);
            if (civil.get(fromString(CIVIL_RECORD_UTC_OFFSET)) instanceof BMap<?, ?> offset) {
                BigDecimal offsetSeconds = offset.get(fromString(ZONE_OFFSET_RECORD_SECOND)) instanceof BDecimal s ?
                        s.decimalValue() : BigDecimal.ZERO;
                ZoneOffset zoneOffset = ZoneOffset.ofHoursMinutesSeconds(getIntField(offset, ZONE_OFFSET_RECORD_HOUR),
                        getIntField(offset, ZONE_OFFSET_RECORD_MINUTE),
                        offsetSeconds.setScale(0, RoundingMode.HALF_UP).intValueExact());
                return OffsetDateTime.of(localDateTime, zoneOffset);
            }
            return Timestamp.valueOf(localDateTime);
        } catch (DateTimeException | ArithmeticException e) {
            throw new ConversionError("The time:Civil attribute value is not a valid date-time: " + e.getMessage(),
                    e);
        }
    }

    private static int getIntField(BMap<?, ?> map, String field) {
        return Math.toIntExact((Long) map.get(fromString(field)));
    }
}
