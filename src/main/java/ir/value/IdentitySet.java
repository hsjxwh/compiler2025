package ir.value;

import ir.value.constant.ConstantExpr;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public class IdentitySet {
//    private final Object object=new Object();
//    IdentityHashMap<ConstantExpr,Object> map = new IdentityHashMap<>();
    private final Set<ConstantExpr> set = Collections.newSetFromMap(new IdentityHashMap<>());
    //是否成功加入,成功则返回null，已存在返回旧值不插入
    public boolean add(ConstantExpr e) {
        return set.add(e);
    }
}
