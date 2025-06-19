package eco.earth21.seqcarbon.poc01;

import eco.earth21.dust.DustConsts;
import eco.earth21.dust.utils.net.DustNetConsts;
import eco.earth21.dust.utils.stream.DustStreamConsts;

public interface SeqCarbonConsts extends DustConsts, DustNetConsts, DustStreamConsts {

	String SQC_META_author = "seqcarbon.earth21.eco";
	String SQC_META_version = "1.0";

	String SQC_seqCarbon = "seqCarbon";

	String SQC_FN_ENTITYCATALOG = "EntityCatalog.json";
	
	String SQC_CFGTYPE_ENTITYCATALOG = "EntityCatalog";
	String SQC_CFGTYPE_ENTITY = "Entity";
	String SQC_CFGTYPE_PROTOCOL = "Protocol";
	
	String SQC_CFG_entities = "entities";
	String CFG_protocolRoot = "protocolRoot";
	String CFG_protocols = "protocols";
	String CFG_mainProtocol = "mainProtocol";
	String CFG_templates = "templates";
	String CFG_propertySheet = "propertySheet";
	
	String SQC_activeItems = "activeItems";
	
	String SQC_Entity = "Entity";
	
	String SQC_Footprint = "Footprint";
	String SQC_Job = "Job";
	String SQC_JobAsset = "JobAsset";
	String SQC_Product = "Product";
	String SQC_JobMaterial = "JobMaterial";
	String SQC_Binary = "Binary";
	
	String SQC_infoTables = "infoTables";
	String SQC_indicators = "indicators";
	
	String SQC_amount = "amount";
	String SQC_startJob = "startJob";
	String SQC_endJob = "endJob";

	String SQC_binaryType = "binaryType";
	String SQC_binaryPath = "binaryPath";
	String SQC_itemMap = "itemMap";
	
	

	String SQC_CMD_xbrl = "xbrl";
	

	
}
