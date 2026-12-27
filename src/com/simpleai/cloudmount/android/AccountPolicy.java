package com.simpleai.cloudmount.android;
import java.util.*;
import java.util.function.Function;

/** Non-Android account identity policy, also used by the encrypted store. */
final class AccountPolicy {
 static <T> T find(Collection<T> entries,String epoch,Function<T,String> id){if(epoch==null)return null;for(T t:entries)if(epoch.equals(id.apply(t)))return t;return null;}
 static <T> void addOrReplace(List<T> entries,Set<String> writable,String replace,T next,Function<T,String> id){String ep=id.apply(next);if(find(entries,ep,id)!=null||replace==null&&entries.size()>=100)throw new IllegalStateException();if(replace!=null){T old=find(entries,replace,id);if(old==null)throw new IllegalStateException();entries.remove(old);writable.remove(replace);}entries.add(next);writable.remove(ep);}
 static <T> String remove(List<T> entries,Set<String> writable,String active,String epoch,Function<T,String> id){T old=find(entries,epoch,id);if(old==null)throw new IllegalStateException();entries.remove(old);writable.remove(epoch);return epoch.equals(active)?entries.isEmpty()?"":id.apply(entries.get(0)):active;}
 static <T> boolean writable(Collection<T> entries,Set<String> write,String epoch,Function<T,String> id){return find(entries,epoch,id)!=null&&write.contains(epoch);}
}
