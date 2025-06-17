package eco.earth21.dust.utils.dev;

import java.util.Map;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustConsts.GenAgent;
import eco.earth21.dust.utils.DustUtilsConsts;

public class DustDevAgentLog extends GenAgent implements DustUtilsConsts {
	
	String logPrefix;
	EventLevel level;
	MindStatus retVal;
	
	public DustDevAgentLog(String logPrefix) {
		this(logPrefix, EventLevel.Info, MindStatus.Accept);
	}
	
	public DustDevAgentLog(String logPrefix, EventLevel level, MindStatus retVal) {
		this.logPrefix = logPrefix;
		this.level = level;
		this.retVal = retVal;
	}

	@Override
	public MindStatus agentBegin(Map<String, Object> params) throws Exception {
		Dust.log(level, logPrefix, XDC_CMD_GEN_begin, params);
		return retVal;
	}

	@Override
	public MindStatus agentProcess(Map<String, Object> params) throws Exception {
		Dust.log(level, logPrefix, XDC_CMD_GEN_process, params);
		return retVal;
	}

	@Override
	public MindStatus agentEnd(Map<String, Object> params) throws Exception {
		Dust.log(level, logPrefix, XDC_CMD_GEN_end, params);
		return retVal;
	}

}
