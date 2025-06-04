package eco.earth21.dust.utils;

import eco.earth21.dust.DustConsts;

//@SuppressWarnings({ "rawtypes", "unchecked" })
public interface DustUtilsConsts extends DustConsts {
	interface ItemCreator<Type> {
		Type create(Object key, Object... hints);
	}


}
