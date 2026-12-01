// Copyright (c) 2026, Choreo Labs LLC. (https://choreolabs.com).
//
// Choreo Labs licenses this file to you under the Apache License,
// Version 2.0 (the "License"); you may not use this file except
// in compliance with the License.
// You may obtain a copy of the License at
//
//    http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing,
// software distributed under the License is distributed on an
// "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
// KIND, either express or implied. See the License for the
// specific language governing permissions and limitations
// under the License.

import ballerinax/oracledb;

type Xml xml;

type XmlAlias Xml;

type Int int;

public function main() returns error? {
    oracledb:IntervalYearToMonthOutParameter yearToMonthOut = new;
    oracledb:IntervalYearToMonth yearToMonth = check yearToMonthOut.get(oracledb:IntervalYearToMonth);

    oracledb:IntervalDayToSecondOutParameter dayToSecondOut = new;
    oracledb:IntervalDayToSecond dayToSecond = check dayToSecondOut.get(oracledb:IntervalDayToSecond);

    oracledb:XmlOutParameter xmlOut = new;
    xml xmlVal = check xmlOut.get(Xml);
    xmlVal = check xmlOut.get(XmlAlias);

    typedesc<xml> xmlType = Xml;
    xmlVal = check xmlOut.get(xmlType);

    oracledb:XmlOutParameter invalidXmlOut = new;
    int invalidVal = check invalidXmlOut.get(Int);
}
