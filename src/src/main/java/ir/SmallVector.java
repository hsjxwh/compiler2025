package ir;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import tool.MyFunctionInterface;

import java.util.Arrays;

public final class SmallVector<T>{
    //此结构存储的元素
    private Object[] contains;
    //存储的元素容量
    private int elementsCapacity;
    //存储的元素数量
    private int size=0;

    public SmallVector(int elementsCapacity) {
        this.elementsCapacity = elementsCapacity;
        contains=new Object[elementsCapacity];
    }

    public SmallVector(){
        this.elementsCapacity = 8;
        contains = new Object[elementsCapacity];
    }

    public Value[] initOtherValueArray(Value[] values,int index){
        Value[] indexValue=(Value[]) contains[index];
        if (size > 0) System.arraycopy(indexValue, 0, values, index, size);
        return values;
    }

    //遍历LLVMType对象进行操作
    public void forEach(MyFunctionInterface.Processor<LLVMType> processor){
        for(int i=0;i<size;i++){
            processor.process((LLVMType) contains[i],i);
        }
    }

    //遍历BasicBlock对象进行操作
    public void forEachBasicBlock(MyFunctionInterface.Processor<BasicBlock> processor){
        for(int i=0;i<size;i++){
            processor.process((BasicBlock) contains[i],i);
        }
    }

    //遍历集合中所有基本快并进行相应的操作
    public void createPhiNode(MyFunctionInterface.Processor<BasicBlock> processor){
        for(int i=0;i<size;i++){
            processor.process((BasicBlock) contains[i],i);
        }
    }

    @SuppressWarnings("unchecked")
    public T getElement(int index){
        if(index<0 || index>=size){
            throw new IllegalArgumentException("SmallVector获取元素的时候索引不在合法范围内");
        }
        return (T)contains[index];
    }

    public void add(T element) {
        if(size==elementsCapacity){
            int newCapacity=Math.max((int)(size*1.5),size+1);
            Object[] newContains = new Object[newCapacity];
            System.arraycopy(contains,0,newContains,0,elementsCapacity);
            contains = newContains;
            elementsCapacity=newCapacity;
        }
        contains[size++] = element;
    }

    //将参数数组的内容存放在当前数组中有效元素的后面
    public void addAll(T[] elements) {
        ensureCapacity(elements.length+size);
        System.arraycopy(elements, 0, contains, size, elements.length);
        size += elements.length;
    }

    public void ensureCapacity(int minCapacity) {
        if(minCapacity<=elementsCapacity){
            return;
        }
        int newCapacity = Math.max(Math.max((int)(size*1.5),elementsCapacity+1), minCapacity);
        Object[] newContains = new Object[newCapacity];
        System.arraycopy(contains,0,newContains,0,elementsCapacity);
        contains = newContains;
    }

    public void clear(){
        Arrays.fill(contains, 0, size, null);
        size=0;
    }

    public boolean isEmpty(){
        return size==0;
    }

    public int getSize() {
        return size;
    }

    public boolean isAllConst(){
        Value[] values=(Value[])contains;
        for(int i=0;i<size;i++){
            if(!values[i].isConstant()){
                return false;
            }
        }
        return true;
    }

    public boolean contains(T target){
        if(target==null)
            return false;
        for(int i=0;i<size;i++)
            if(contains[i]==target)
                return true;
        return false;
    }

    //仅用于数组初始化
    public void setIndexV(Value value){
        contains[size]=value;
    }

    //设置大小，仅用于数组初始化
    public void setSize(int size){
        this.size=size;
    }

    public int getElementsCapacity() {
        return elementsCapacity;
    }

    public Value[] getContains(){
        Value[] values=new Value[size];
        for(int i=0;i<size;i++){
            values[i]=(Value) contains[i];
        }
        return values;
    }
}