package eco.earth21.dust.utils.aaa;

import java.security.Provider;
import java.security.SecureRandom;
import java.security.Security;

import eco.earth21.dust.Dust;
import eco.earth21.dust.utils.DustUtilsConsts;

public class DustAaaUtils implements DustUtilsConsts {
	
	public static byte[] createSalt() {
		SecureRandom random = new SecureRandom();
		byte[] salt = new byte[16];
		random.nextBytes(salt);
		return salt;
	}
	
	public static void dumpSecProviders() {
		for ( Provider p : Security.getProviders() ) {
			Dust.log(EventLevel.Trace, p);
		}
	}


}
