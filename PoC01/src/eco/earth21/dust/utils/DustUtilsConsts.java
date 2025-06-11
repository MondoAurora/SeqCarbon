package eco.earth21.dust.utils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import eco.earth21.dust.DustConsts;
import eco.earth21.dust.DustException;

@SuppressWarnings({ "rawtypes", "unchecked" })
public interface DustUtilsConsts extends DustConsts {
	interface ItemCreator<Type> {
		Type create(Object key, Object... hints);
	}
	
	class ItemCreatorSimple<Type> implements ItemCreator<Type> {

		Class cc;

		public ItemCreatorSimple(Class cc) {
			this.cc = cc;
		}

		@Override
		public Type create(Object key, Object... hints) {
			try {
				return (Type) cc.getDeclaredConstructor().newInstance();
			} catch (Throwable e) {
				return DustException.wrap(e, key, hints);
			}
		}
	}


	ItemCreator<Map> MAP_CREATOR = new ItemCreatorSimple<>(HashMap.class);
	ItemCreator<Map> SORTEDMAP_CREATOR = new ItemCreatorSimple<>(TreeMap.class);
	ItemCreator<Set> SET_CREATOR = new ItemCreatorSimple<>(HashSet.class);
	ItemCreator<Set> SORTEDSET_CREATOR = new ItemCreatorSimple<>(TreeSet.class);
	ItemCreator<ArrayList> ARRAY_CREATOR = new ItemCreatorSimple<>(ArrayList.class);

}
