package eco.earth21.dust.utils.expr;

public interface DustExprMvelConsts extends eco.earth21.dust.utils.DustUtilsConsts {

	public interface MvelDataWrapper {
		Number getNum(String conceptId);
		boolean exists(Object key);
		Object get(String key);
	}

	
	public interface MvelUtilsGen {
		boolean exists(Object key);
	}
	
}
