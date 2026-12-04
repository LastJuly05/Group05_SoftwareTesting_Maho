package internal

import com.kms.katalon.core.configuration.RunConfiguration
import com.kms.katalon.core.main.TestCaseMain


/**
 * This class is generated automatically by Katalon Studio and should not be modified or deleted.
 */
public class GlobalVariable {
     
    /**
     * <p>Profile default : MahoCommerce Admin URL</p>
     */
    public static Object ADMIN_URL
     
    /**
     * <p>Profile default : MahoCommerce Admin Username</p>
     */
    public static Object ADMIN_USER
     
    /**
     * <p>Profile default : MahoCommerce Admin Password</p>
     */
    public static Object ADMIN_PASS
     
    /**
     * <p>Profile default : Base timeout in seconds</p>
     */
    public static Object TIMEOUT_SEC
     

    static {
        try {
            def selectedVariables = TestCaseMain.getGlobalVariables('default')
			selectedVariables += TestCaseMain.getGlobalVariables(RunConfiguration.getExecutionProfile())
    
            ADMIN_URL = selectedVariables['ADMIN_URL']
            ADMIN_USER = selectedVariables['ADMIN_USER']
            ADMIN_PASS = selectedVariables['ADMIN_PASS']
            TIMEOUT_SEC = selectedVariables['TIMEOUT_SEC']
            
        } catch (Exception e) {
            TestCaseMain.logGlobalVariableError(e)
        }
    }
}
