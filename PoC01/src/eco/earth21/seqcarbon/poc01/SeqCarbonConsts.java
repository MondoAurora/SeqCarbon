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
	String CFG_processGraph = "processGraph";
	
	String SQC_activeItems = "activeItems";
	
	String SQC_Type_Entity = "Entity";
	String SQC_Type_Asset = "Asset";
	String SQC_Type_StockMaterial = "StockMaterial";
	String SQC_Type_Job = "Job";
	String SQC_Type_JobItem = "JobItem";
	String SQC_Type_Product = "Product";
	String SQC_Type_UsedResources = "UsedResources";
	String SQC_Type_Footprint = "Footprint";
	String SQC_Type_Binary = "Binary";
	
	String SQC_infoTables = "infoTables";
	String SQC_indicators = "indicators";
	
	String SQC_amount = "amount";
	String SQC_job = "job";
	String SQC_startJob = "startJob";
	String SQC_endJob = "endJob";
	
	String SQC_jobStatus = "jobStatus";
	String SQC_jobType = "jobType";
	String SQC_jobItemType = "jobItemType";
	
	

	String SQC_binaryType = "binaryType";
	String SQC_binaryPath = "binaryPath";
	String SQC_itemMap = "itemMap";
	
	String SQC_Planned = "Planned";
	String SQC_Done = "Done";
	String SQC_Late = "Late";
	String SQC_Dropped = "Dropped";
	
	String SQC_calcFootprints = "calcFootprints";
	
	String SQC_footprintScope3 = "footprintScope3";
	String SQC_footprintTotal = "footprintTotal";
	
	

	String SQC_CMD_xbrl = "xbrl";
	

	
}
