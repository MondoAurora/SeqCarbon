package eco.earth21.dust.utils.net;

import eco.earth21.dust.utils.DustUtilsConsts;

public interface DustNetConsts extends DustUtilsConsts {
	
	int NO_PORT_SET = -1;

	String CHARSET_POSTFIX_UTF8 = "; charset=UTF-8";

	String MEDIATYPE_UTF8_TEXT = "text/plain" + CHARSET_POSTFIX_UTF8;
	String MEDIATYPE_UTF8_HTML = "text/html" + CHARSET_POSTFIX_UTF8;
	String MEDIATYPE_UTF8_CSV = "text/csv" + CHARSET_POSTFIX_UTF8;
	String MEDIATYPE_UTF8_XML = "text/xml" + CHARSET_POSTFIX_UTF8;

	String MEDIATYPE_JSON = "application/json";
	String MEDIATYPE_JSONAPI = "application/vnd.api+json";
	String MEDIATYPE_ZIP = "application/zip";



	String NET_ATT_HOST_PORT = "port";

//	String NET_ATT_SSLINFO_PORT = "";
//	String NET_ATT_SSLINFO_STOREPATH = "";
//	String NET_ATT_SSLINFO_STOREPASS = "";
//	String NET_ATT_SSLINFO_KEYMANAGERPASS = "";

	String NET_ATT_SRVCALL_REQUEST = "srvcallRequest";
	String NET_ATT_SRVCALL_RESPONSE = "srvcallResponse";
	String NET_ATT_SRVCALL_METHOD = "srvcallMethod";
	String NET_ATT_SRVCALL_PATHINFO = "srvcallPathinfo";
	String NET_ATT_SRVCALL_PAYLOAD = "srvcallPayload";
	String NET_ATT_SRVCALL_HEADERS = "srvcallHeaders";
	String NET_ATT_SRVCALL_ATTRIBUTES = "srvcallAttributes";

	String NET_ATT_SRVCALL_STATUS = "srvcallStatus";
	
	String NET_ATT_payloadName = "payloadName";

	String NET_ATT_sessionData = "dustSessionData";

}
