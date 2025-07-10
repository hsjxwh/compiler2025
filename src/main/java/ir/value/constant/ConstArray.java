package ir.value.constant;

import ir.type.ArrayType;
import ir.value.Value;
import ir.identity.ValueType;

public class ConstArray extends ConstantAggregate{
    protected ConstArray(ArrayType arrayType, Value[] values) {
        super(arrayType, ValueType.ConstantArrayVal, values);
        if(values.length != arrayType.getElementNums())
            throw new IllegalArgumentException("数组长度和实际传过来的数组长度不匹配");
    }

//    Value handleOperandChangeImpl(Value from, Value to) {
//
//    }

    //返回数组占用的总字节数
    public int getDataSize(){
        return ((ArrayType)getType()).getDataSize();
    }

    public static ConstArray get(ArrayType type,Value[] values){
        return new ConstArray(type, values);
    }

    @Override
    public String printInform() {
        StringBuilder stringBuilder = new StringBuilder();
        ArrayType arrayType = (ArrayType)getType();
        if(arrayType.getElementType().isAggregateType()){
            stringBuilder.append("[");
            stringBuilder.append(arrayType.getElementType().printInform());
            stringBuilder.append("]").append("[");
            System.out.print(stringBuilder);
            for(int i=0,len=arrayType.getElementNums();i<len;i++){
                getOperand(i).printInform();
            }
            System.out.println("]");
        }
        else{
            stringBuilder.append(arrayType.getElementType().printInform());
            stringBuilder.append(" [");
            for(int i=0,len=arrayType.getElementNums();i<len;i++){
                Value value=getOperand(i);
                stringBuilder.append(value.getType().printInform()).append(" ");
                stringBuilder.append(value.printInform());
                if(i!=len-1){
                    stringBuilder.append(", ");
                }
            }
            System.out.print(stringBuilder);
        }
        return null;
    }
}
