package asm;

import ir.value.constant.Constant;
import ir.value.constant.ConstantFloat;
import ir.value.constant.ConstantInt;

import java.util.HashMap;
import java.util.Map;

public final class ImmPool {
    public static final Map<Integer,Imm> integerImmHashMap = new HashMap<>();
    public static final Map<Float,Imm> floatImmHashMap = new HashMap<>();

    public static Imm getImm(Constant constant) {
        if(constant instanceof ConstantInt constantInt)
            return integerImmHashMap.computeIfAbsent(constantInt.getValue(),k->new Imm(constant));
        else
            return floatImmHashMap.computeIfAbsent(((ConstantFloat) constant).getValue(),k->new Imm(constant));
    }


    public static Imm getImm(int value){
        return integerImmHashMap.computeIfAbsent(value,k->new Imm(value));
    }
}
