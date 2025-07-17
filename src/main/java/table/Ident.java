package table;
import generate.CompilerParser;
import ir.type.LLVMType;
import ir.value.Value;
import tool.Tool;

import java.util.*;
import java.util.Map;

//变量/常量在符号表中的存储的类型
public class Ident {
    //标识符类型
    Type type;
    //标识符名字
    String name;
    //是否是参数
    boolean isArg=false;
    //是参数的化存索引
    int argsIndex=-1;
    //为true则当前标识符为常量
    boolean isFinal=false;
    //全局标识符的地址,或者局部大数组的地址
    Value address;
    //局部数组对应的具体值的语法树，用于懒加载数组的元素值
    CompilerParser.InitValContext initVal=null;
    //局部数组初始化的时候所使用的数据
    Map<String,Value> ssaVersion;
    //为true则当前标识符代表的常量或者变量为数组
    boolean isArray=false;
    //为数组时，列表中的值一次是数组的维度的分组数目，arr[2][3][4]对应{2，3，4}
    List<Integer> dimensionList=new ArrayList<>();
    /*取数组的值时每个维度的索引，当长度为零表示整个数组传过去
            如arr[2][3]数组取arr[0][1]的值realParams为{0，1}
            如int arr[2][3]数组取arr[0]给函数add(int arr[])传参，add(arr[0]),此时realParams为{0}
     */
    List<Integer> realParams=new ArrayList<>();
    //当此标识符表示一个数组时的值
    ArrayList<String> values;
    //当此标识符代表常量的时候，存储它的值，也用于辅助判断获取数组元素时[]是否是负数，也用于用于全局标识符初始化存储访问数组得到的临时值
    String value;
    //判断运算结果是否使用了！单目运算符
    boolean useBang=false;
    //是否是全局标识符
    boolean isGlobal=false;
    //中间代码对应的类型类
    LLVMType irTy;
    //是否是大数组，大数组会把内存分配指令存在当前的address成员中,此变量对局部数组有效
    boolean isBigArray=false;
//    //延迟初始化
//    boolean lazyInit=false;
    //数组是否是全零
    boolean allZero=false;


    public Ident(String type,List<Integer> dimensionList){
        this.type=new Type(type);
        this.dimensionList=dimensionList;
    }

    public Ident(Ident ident,String name){
        this.name=name;
        this.type=ident.type;
        if(ident.isArray()){
            this.isArray=true;
            int index= Tool.realParamsSize(ident.getDimensionList(),ident.getRealParams());
            List<String> values=ident.getValues();
            for(int i=index;i<values.size();i++){
                this.values.add(values.get(i));
            }
        }
        else {
            this.value=ident.value;
        }
    }

    public Ident(String type) {
        this.type = new Type(type);
    }

    public Ident(String type, String name, List<Integer> dimensionList) {
        this.type = new Type(type);
        this.name = name;
        this.dimensionList = dimensionList;

    }

    public Ident(Type type, boolean isFinal) {
        this.type = type;
        this.isFinal = isFinal;
    }

    //单标识符
    public Ident(String type, String name,boolean isFinal,String value) {
        this.type = new Type(type);
        this.name = name;
        this.isFinal = isFinal;
        this.value = value;
    }

    //数组标识符
    public Ident(String type, String name,boolean isFinal,ArrayList<String> values) {
        this.type = new Type(type);
        this.name = name;
        this.isFinal = isFinal;
        this.values = values;
    }

    public Ident(String type, String value) {
        this.type = new Type(type);
        this.value = value;
        this.isFinal=true;
    }

    public Ident(String type, boolean isArray,boolean isFinal) {
        this.type = new Type(type);
        this.isArray = isArray;
        this.isFinal = isFinal;
    }

    public Ident(String type, String name, boolean isFinal) {
        this.isFinal = isFinal;
        this.type = new Type(type);
        this.name = name;
    }

    public Ident(boolean isArray,boolean isFinal, String type, String name, List<Integer> dimensionList) {
        this.isArray = isArray;
        this.isFinal = isFinal;
        this.type = new Type(type);
        this.name = name;
        this.dimensionList = dimensionList;
    }

    public Ident(ArrayList<Integer> dimensionList, boolean isFinal, String type, String name) {
        this.dimensionList = dimensionList;
        this.isFinal = isFinal;
        this.type = new Type(type);
        this.name = name;
    }

    //对全局标识符进行默认赋值的方法
    public void initialVar(List<Integer> dimensionList) {
        if(dimensionList!=null&&!dimensionList.isEmpty()){
            values=new ArrayList<>();
            int size=Tool.getGroupSize(dimensionList,-1);
            for(int i=0;i<size;i++){
                values.add(type.getType().equals("int") ? "0" : "0.0");
            }
        }
        else {
            if(type.getType().equals("int"))
                value="0";
            else
                value="0.0";
        }
    }


    /*
        get,set方法
    */

    public Value getAddress() {
        return address;
    }

    public void setAddress(Value v) {
        this.address = v;
    }

    public boolean isUseBang() {
        return useBang;
    }

    public void setUseBang(boolean useBang) {
        this.useBang = useBang;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public List<Integer> getRealParams() {
        return realParams;
    }

    public void setRealParams(List<Integer> realParams) {
        this.realParams = realParams;
    }

    public String getType() {
        return type.getType();
    }

    public void setType(String type) {
        this.type = new Type(type);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isFinal() {
        return isFinal;
    }

    public void setFinal(boolean aFinal) {
        isFinal = aFinal;
    }

    public boolean isArray() {
        return isArray;
    }

    public void setArray(boolean array) {
        isArray = array;
    }

    public List<Integer> getDimensionList() {
        return dimensionList;
    }

    public void setDimensionList(List<Integer> dimensionList) {
        this.dimensionList = dimensionList;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public ArrayList<String> getValues() {
        return values;
    }

    public void setValues(ArrayList<String> values) {
        this.values = values;
    }

    public void setIsGlobal() {
        isGlobal=true;
    }

    public boolean getIsGlobal() {
        return isGlobal;
    }

    public LLVMType getIrTy() {
        return irTy;
    }

    public void setIrTy(LLVMType irTy) {
        this.irTy = irTy;
    }

    public CompilerParser.InitValContext getInitVal() {
        return initVal;
    }

    public void setInitVal(CompilerParser.InitValContext initVal) {
        this.initVal = initVal;
    }

    //浅拷贝，防止后续string对应的value被修改
    public void setSsaVersion(Map<String, Value> ssaVersion) {
        this.ssaVersion = new HashMap<>(ssaVersion);
    }

    public boolean isBigArray() {
        return isBigArray;
    }

    public void setBigArray(boolean bigArray) {
        isBigArray = bigArray;
    }

    public boolean isArg() {
        return isArg;
    }

    public void setArg(boolean arg) {
        isArg = arg;
    }

    public int getArgsIndex() {
        return argsIndex;
    }

    public void setArgsIndex(int argsIndex) {
        this.argsIndex = argsIndex;
    }

    public boolean isAllZero() {
        return allZero;
    }

    public void setAllZero(boolean allZero) {
        this.allZero = allZero;
    }

    //    public boolean isLazyInit() {
//        return lazyInit;
//    }
//
//    public void setLazyInit(boolean lazyInit) {
//        this.lazyInit = lazyInit;
//    }

    @Override
    public String toString() {
        return name+
                ":type=" + getType() +
                ", isFinal=" + isFinal +
                ", isArray=" + isArray
                ;
    }
}
