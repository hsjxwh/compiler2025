package ir.value.constant;

import ir.type.LLVMType;
import ir.value.Value;

//表示常量聚合数据类型
public class ConstantAggregate extends Constant{

    protected ConstantAggregate(LLVMType type, int valueType, Value[] values) {
        super(type, valueType, values.length);
        //初始化操作数链表
        initOperand(values,0);
    }
}
