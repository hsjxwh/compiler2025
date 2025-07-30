package ir.type;

import ir.identity.LLVMTypesEN;
//数组的类型类
public class ArrayType extends LLVMType{
    //子元素的类型
    LLVMType containedType;
    //子元素个数
    int elementNums;
    //子元素大小
    int dataSize=0;
    public ArrayType(LLVMType type,int elementNum) {
        super(type.getLlvmContext(), LLVMTypesEN.ArrayType);
        containedType = type;
        elementNums = elementNum;
        //复合类型子元素类型
        containedTypes=type;
        //复合类型子元素个数
        numberContainedTypes=1;
        setAlignment(type.getAlignment());
        if(!(type instanceof ArrayType))
            setBitNum(elementNum*type.getBitNum());
    }

    //数组子类型是否合法
    public static boolean isValidElementType(LLVMType containedType){
        return !containedType.isVoid()&&
                    !containedType.isLabel()&&
                    !containedType.isFunctionTyType();
    }

    //整数数组所占用字节的大小
    public int getDataSize() {
        if(dataSize==0){
            if(containedType instanceof ArrayType arrayType){
                dataSize= elementNums*arrayType.getDataSize();
            }
            else{
                dataSize= elementNums*(containedType.getAlignment());
            }
        }
        return dataSize;
    }

    public LLVMType getElementType() {
        if(containedType.isAggregateType())
            return ((ArrayType) containedType).getElementType();
        return containedType;
    }

    @Override
    public int getBitNum() {
        if(bitNum==0){
            bitNum=elementNums*containedType.getBitNum();
        }
        return bitNum;
    }

    //当前数组子元素数量，可能是一个数组，也可能是最小元素单位（基础类型）
    public int getElementNums() {
        return elementNums;
    }

    public static ArrayType get(LLVMType type,int elementNum) {
        if(!isValidElementType(type))
            throw new IllegalArgumentException("数组子元素类型不合法");
        return new ArrayType(type,elementNum);
    }

    //当前元素基本类型单位元素的数量
    public int getSmallestElementSize() {
        if(containedType instanceof ArrayType arrayType){
            return elementNums*arrayType.getSmallestElementSize();
        }
        else
            return elementNums;
    }

    //当前元素基本类型单位元素的类型
    public LLVMType getSmallestElementType() {
        if(containedType instanceof ArrayType arrayType){
            return arrayType.getElementType();
        }
        else
            return containedType;
    }

    public LLVMType getContainedType(){
        return containedType;
    }

    @Override
    public String printInform() {
        return "["+elementNums+"*"+containedType.printInform()+"]";
    }
}
