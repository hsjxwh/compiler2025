package ir.value.use;

import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.PHINode;
import tool.MyFunctionInterface;


/*
        分级存储机制：（1）小型直接用成员变量（2个或以下个操作数
                   （2）用数组存放操作数
*/
public class User extends Value {
    //小存储模式容量
    public static final int INLINE_CAP=2;
    //存储模式，0，1分别为小中
    private byte storageMode;
    //小型存储
    Use operand0,operand1;
    private final int stepLength=4;
    //中型存储的数组，
    Use[] operands;
    //容量
    int size;
    protected User(LLVMType type, int subClassId,int length) {
        super(type, subClassId);
        //初始化容量
        size = length;
        if(size <=INLINE_CAP){
            storageMode=0;
        }
        else{
            storageMode=1;
        }
    }
    //获取操作数的value的方法
    public Value getOperand(int index){
        if(storageMode==0){
            if (index == 0) return operand0.getVal();
            if (index == 1) return operand1.getVal();
        }
        else if(index<numberUseOperate)
            return operands[index].getVal();
        throw new IllegalArgumentException("method getOperand index out of range");
    }

    //获取操作数的use对象
    public Use getUse(int index){
        if(storageMode==0){
            if (index == 0) return operand0;
            if (index == 1) return operand1;
        }
        else if(index<numberUseOperate)
            return operands[index];
        throw new IllegalArgumentException("method getOperand index out of range");
    }

    //在子类中初始化当前user的操作列表,此方法中操作数初始长度和v数组长度相同
    //此方法会利用value对象新建新的use列表
    public void initOperand(Value[] v,int index) {
        for(int i=0;i<v.length;i++){
            initOperand(v[i],i+index);
        }
    }

    //专门用来来phi节点来设置value和它的来源block的指令,phi指令也只能用这一个方法来设置操作数
    public void initOperand(BasicBlock block, Value value) {
        if(!(this instanceof PHINode))
            throw new IllegalArgumentException("此方法仅适用于PHINode指令");
        Use useBlock=new Use(this);
        useBlock.set(block);
        Use useValue=new Use(this);
        useValue.set(value);
        if(numberUseOperate==0){
            operand0=useBlock;
            operand1=useValue;
            size=INLINE_CAP;
            storageMode=0;
            numberUseOperate=INLINE_CAP;
            return;
        }
        //容量不够扩容
        if(numberUseOperate==size){
            storageMode=1;
            size+=4;
            Use[] uses=new Use[size];
            if(numberUseOperate==INLINE_CAP){
                uses[0]=operand0;
                uses[1]=operand1;
            }
            else{
                System.arraycopy(operands,0,uses,0,size-4);
            }
            operands=uses;
        }
        operands[numberUseOperate++]=useBlock;
        operands[numberUseOperate++]=useValue;
    }

    //初始化某个位置的操作数
    protected void initOperand(Value v,int index) {
        Use now=new Use(this);
        now.set(v);
        if (storageMode == 0) {
            if (index == 0){
                if(operand0==null){
                    numberUseOperate++;
                }
                operand0 = now;
            }
            else{
                if(operand1==null){
                    numberUseOperate++;
                }
                operand1 = now;
            }
        } else {
            if(operands==null){
                operands=new Use[size];
            }
            if(operands[index]==null){
                numberUseOperate++;
            }
            operands[index] = now;
        }
    }

    //为双操作数指令初始u哈操作数的方法
    public void setOperandForBinaryOperator(Value leftValue,Value rightValue){
        operand0=new Use(this);
        operand0.set(leftValue);
        operand1=new Use(this);
        operand1.set(rightValue);
        numberUseOperate=2;
    }

    //为一元操作指令初始化操作数的方法
    protected void setOperandForUnaryOperator(Value operand){
        operand0=new Use(this);
        operand0.set(operand);
        numberUseOperate=1;
    }

    //在子类中初始化当前user的操作列表,此方法中操作数初始长度和uses数组长度相同
    //单纯复制use列表而不根据其value新建use对象
    protected void copyOperand(Use[] uses) {
        if(uses.length<=INLINE_CAP){
            for(int i=0;i<uses.length;i++){
                if(i==0)
                    operand0=uses[i];
                else operand1=uses[i];
            }
        }
        else {
            operands=new Use[uses.length];
            numberUseOperate=uses.length;
            System.arraycopy(uses, 0, operands, 0, uses.length);
        }
    }

    //返回操作数的use数组
    public Use[] getOperandsList() {
        if(storageMode==0){
            if(numberUseOperate==INLINE_CAP)
                return new Use[]{operand0,operand1};
            else
                return new Use[]{operand0};
        }
        else
            return operands;
    }

    //返回实际操作对象数组
    public Value[] getOperandValuesList() {
        if(storageMode==0){
            if(numberUseOperate==INLINE_CAP)
                return new Value[]{operand0.val,operand1.val};
            else
                return new Value[]{operand0.val};
        }
        else
            return getUserArrayToValueArray();
    }

    private Value[] getUserArrayToValueArray(){
        Value[] v=new Value[numberUseOperate];
        for(int i=0;i<numberUseOperate;i++){
            v[i]=operands[i].getVal();
        }
        return v;
    }

    //寻找use操作数在所属user的索引位置
    public int getOperandIndex(Use use) {
        if(storageMode==0){
            if(use==operand0)
                return 0;
            if(use==operand1)
                return 1;
        }
        else {
            if(numberUseOperate>0&&use==operands[0])
                return 0;
            if(numberUseOperate>0&&use==operands[1])
                return 1;
            for(int i=2;i<operands.length;i++){
                if(operands[i]==use){
                    return i;
                }
            }
        }
        //未找到
        return -1;
    }

    //提供回调函数来给其他对象变量此user的操作数value列表,并根据提供的函数对元素进行操作
    public boolean forEachOperand(MyFunctionInterface.Processor<Use> processor){
        if(storageMode==0){
            if(numberUseOperate>0&& processor.process(operand0,0)){
                return true;
            }
            return numberUseOperate > 1 && processor.process(operand1,1);
        }
        else {
            //操作数过多的时候，循环展开
            if(numberUseOperate>8){
                int i=0,limit=numberUseOperate-stepLength+1;
                for(;i<limit;i+=stepLength){
                    if(processor.process(operands[i],i)){
                        return true;
                    }
                    if(processor.process(operands[i+1],i+1)){
                        return true;
                    }
                    if(processor.process(operands[i+2],i+2)){
                        return true;
                    }
                    if(processor.process(operands[i+3],i+3)){
                        return true;
                    }
                }
                for(;i<numberUseOperate;i++){
                    if(processor.process(operands[i],i)){
                        return true;
                    }
                }
            }
            else {
                for(int i=0;i< numberUseOperate;i++){
                    if(processor.process(operands[i],i)){
                        return true;
                    }
                }
            }
        }
        return false;
    }

    //检查从index位置开始的操作数是否和所提供的value引用相同
    public boolean checkIfSameOperandVal(Value value,int index) {
        if(storageMode==0)
            throw new IllegalArgumentException("此方法仅支持非小模式存储的操作数列表");
        for(int i=index;i<numberUseOperate;i++){
            if(operands[i].getVal()!=value){
                return false;
            }
        }
        return true;
    }

    public byte getStorageMode() {
        return storageMode;
    }

//    //将操作数的规模升级
//    public void updateOperandScale(){
//
//    }
//
//    //将操作数的规模下降
//    public void downGradeOperandScale(){
//
//    }
}
