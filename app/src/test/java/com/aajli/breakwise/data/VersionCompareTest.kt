package com.aajli.breakwise.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionCompareTest {
    @Test fun leadingZeroIsIgnored() = assertEquals(0, VersionCompare.compare("1.4.01", "1.4.1"))
    @Test fun correctionIsNewerThanBase() = assertTrue(VersionCompare.compare("1.4.01", "1.4.0") > 0)
    @Test fun comparesNumbersNotText() = assertTrue(VersionCompare.compare("1.10.0", "1.9.0") > 0)
    @Test fun missingPartsAreZero() = assertEquals(0, VersionCompare.compare("2.0", "2.0.0"))
    @Test fun olderIsNegative() = assertTrue(VersionCompare.compare("1.5.0", "1.8.0") < 0)
    @Test fun garbageCountsAsZero() = assertEquals(0, VersionCompare.compare("abc", "0"))
}
