package eco.earth21.dust.utils.aaa;

import java.security.spec.KeySpec;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustConsts;
import eco.earth21.dust.DustException;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.net.DustNetConsts;

// https://stackoverflow.com/questions/1536054/how-to-convert-byte-array-to-string-and-vice-versa
// https://www.baeldung.com/java-password-hashing

public abstract class DustAaaAgent extends DustConsts.GenAgent implements DustAaaConsts, DustNetConsts {
	private static final String HASH_FN = "PBKDF2WithHmacSHA1";

	SecretKeyFactory keyFactory;
	byte[] salt;

	@Override
	protected MindStatus agentInit(Map<String, Object> params) throws Exception {

		String bSalt = Dust.access(MindAccess.Peek, null, getConfig(), DAC_salt);

		if (DustUtils.isEmpty(bSalt)) {
			byte[] salt = DustAaaUtils.createSalt();
			bSalt = new String(Base64.getEncoder().encode(salt));

			DustException.wrap(null, "The authenticator module is not configured, please add the following line: \"salt\" : \"" + bSalt + "\"");
		}

		salt = Base64.getDecoder().decode(bSalt.getBytes());
		keyFactory = SecretKeyFactory.getInstance(HASH_FN);

		if (chkDevFlags(XDC_devFlags_test)) {
			boolean test = checkPasswordHash("password", "OQHwGNys53vCLIT28nWp7w==");
			Dust.log(EventLevel.Trace, "Password check", test);
			
//			Dust.log(EventLevel.Trace, "Password check", getHash("s3qCarbon"));
			
			
		}

		return super.agentInit(params);
	}

	protected boolean checkRole(Object user, Object request) {
		Collection<String> reqRoles = Dust.access(MindAccess.Peek, null, request, DAC_role);

		if (null == reqRoles) {
			return true;
		}

		Collection<String> userRoles = Dust.access(MindAccess.Peek, null, user, DAC_role);

		if (null == userRoles) {
			return false;
		}

		return reqRoles.isEmpty() ? true : !Collections.disjoint(reqRoles, userRoles);
	}

	protected boolean checkPassword(Object user, String input) {
		if (DustUtils.isEmpty(input)) {
			return false;
		}

		String hash = Dust.access(MindAccess.Peek, null, user, DAC_password);

		return DustUtils.isEmpty(hash) ? false : checkPasswordHash(input, hash);
	}

	protected boolean checkPasswordHash(String password, String hash) {
		try {
			String pwHashStr = getHash(password);

			Dust.log(EventLevel.Trace, this.getClass().getName(), "Password testing", password, hash, pwHashStr);

			return DustUtils.isEqual(hash, pwHashStr);
		} catch (Throwable e) {
			Dust.log(EventLevel.Exception, this.getClass().getName(), "Password check internal error", e);
		}

		return false;
	}

	public String getHash(String password) throws Exception {
		KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 65536, 128);
		byte[] pwHash = keyFactory.generateSecret(spec).getEncoded();
		String pwHashStr = new String(Base64.getEncoder().encode(pwHash));
		return pwHashStr;
	}

}
