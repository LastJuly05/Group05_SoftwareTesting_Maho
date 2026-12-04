import com.kms.katalon.core.annotation.SetUp
import com.kms.katalon.core.annotation.SetupTestCase
import com.kms.katalon.core.annotation.TearDown
import com.kms.katalon.core.annotation.TearDownTestCase
import maho.MahoHelper

@SetUp(skipped = false)
def setUp() {
    MahoHelper.startSuiteSession('TS_23130062_NguyenKhanhDinh')
}

@TearDown(skipped = false)
def tearDown() {
    MahoHelper.endSuiteSession('TS_23130062_NguyenKhanhDinh')
}

@SetupTestCase(skipped = true)
def setupTestCase() {
}

@TearDownTestCase(skipped = true)
def tearDownTestCase() {
}