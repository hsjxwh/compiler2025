package table;

import AntlrGenerate.CompilerParser;
import Tool.Tool;
import org.bytedeco.llvm.LLVM.LLVMTypeRef;
import org.bytedeco.llvm.LLVM.LLVMValueRef;

import java.util.ArrayList;
import java.util.List;

//变量/常量在符号表中的存储的类型
public class Ident {
    //标识符类型
    Type type;
    //标识符名字
    String name;
    //为true则当前标识符为常量
    boolean isFinal=false;
    //当前标识符的地址
    LLVMValueRef address;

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
    List<String> values;
    //当此标识符代表常量的时候，存储它的值，也用于辅助判断获取数组元素时[]是否是负数
    String value;
    //判断运算结果是否使用了！单目运算符
    boolean useBang=false;
    //当此标识符未函数的形参数组的其中一维，且不能编译时求值
    ArrayList<CompilerParser.ExpContext> dimensionWhichNeedToCalculate=new ArrayList<>();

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

    public Ident(String type, String name, List<Integer> dimensionList,ArrayList<CompilerParser.ExpContext> dimensionWhichNeedToCalculate) {
        this.type = new Type(type);
        this.name = name;
        this.dimensionWhichNeedToCalculate = dimensionWhichNeedToCalculate;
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
    public Ident(String type, String name,boolean isFinal,List<String> values) {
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

    //对全局变量进行默认赋值的方法
    public void initialVar(List<Integer> dimensionList) {
        if(dimensionList!=null&&!dimensionList.isEmpty()){
            values=new ArrayList<>();
            for (int integer : dimensionList) {
                for (int j = 0; j < integer; j++) {
                    values.add(type.getType().equals("int") ? "0" : "0.0");
                }
            }
        }
        else {
            if(type.getType().equals("int"))
                value="0";
            else
                value="0.0";
        }
    }

    public LLVMTypeRef getLLVMTypeRef(){
        return type.getLlvmTypeRef();
    }

    /*
        get,set方法
    */

    public boolean isUseBang() {
        return useBang;
    }

    public void setUseBang(boolean useBang) {
        this.useBang = useBang;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public LLVMValueRef getAddress() {
        return address;
    }

    public void setAddress(LLVMValueRef address) {
        this.address = address;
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

    public List<String> getValues() {
        return values;
    }

    public void setValues(List<String> values) {
        this.values = values;
    }

    @Override
    public String toString() {
        return name+
                ":type=" + getType() +
                ", isFinal=" + isFinal +
                ", isArray=" + isArray
                ;
    }
}
