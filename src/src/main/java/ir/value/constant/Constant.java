package ir.value.constant;

import ir.type.LLVMType;
import ir.value.use.User;

//两种不可变行，一种是内容，一种是地址
public class Constant extends User {
    protected Constant(LLVMType type, int vty, int length) {
        super(type, vty, length);
    }

//    public void handleOperandChange(Value from, Value to) {
//        Value replacement=null;
//        //ValueType文件有定义过
//        switch (getSubClassId()){
//
//        }
//        if(replacement==null)
//            return;
//        if(replacement==this)
//            throw new IllegalArgumentException("同一个user对象");
//        replaceAllUsesWith(replacement);
//        java的常量池消除对象方法
//
//    }

//    Value handleOperandChangeImpl(Value from, Value to) {
//        ?
//    }

    public final boolean isSameInstance(Object obj) {
        return this == obj;
    }

    public String getPrintType(){
        return null;
    }
}
