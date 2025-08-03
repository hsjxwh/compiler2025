package tool;

import ir.GlobalStore;
import ir.identity.Compare;
import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.type.PointerType;
import ir.value.Value;
import ir.value.constant.ConstantFloat;
import ir.value.constant.ConstantInt;
import table.Ident;
import java.util.ArrayList;
import java.util.List;

public class Tool {
    //判断需要的数字类型和提供的数字类型是否相等
    public static boolean judgeType(Ident singleDecl, String need){
        return singleDecl.getType().equals(need);
    }

    //获取数组以realList为前缀的时候，第一个元素在列表中的索引
    public static int realParamsSize(List<Integer> dimensionList,List<Integer> realList){
        int res=0,size=realList.size();
        int group=1;
        for(int i=size-1;i>=0;i--){
            if(dimensionList.get(i)<0||realList.get(i)<0){
                return -1;
            }
            res+=realList.get(i)*group;
            group*=dimensionList.get(i);
        }
        return res;
    }

//    //获取可编译时求值函数的已保存固定函数参数的结果
//    public static Ident getCompileGetReturn(FunctionTb functionTb, List<Ident> paramList){
//        HashMap<ArrayList<Ident>,Ident> list= functionTb.getFinalRes();
//        for(ArrayList<Ident> saveParamsList:list.keySet()){
//            boolean res=true;
//            for(int i=0;i<saveParamsList.size();i++){
//                if(!judgeIdentValueEqual(saveParamsList.get(i),paramList.get(i))){
//                    res=false;
//                    break;
//                }
//            }
//            if(res){
//                return list.get(saveParamsList);
//            }
//        }
//        return null;
//    }

    //比较函数调用的时候，实参和保存过的编译时求值的实参列表中某个实参是否相等
    public static boolean judgeIdentValueEqual(Ident need,Ident give){
        boolean res=true;
        if(need.isArray()){
            List<String> needValues=need.getValues();
            List<String> giveValues=give.getValues();
            for(int i=0;i<needValues.size();i++){
                if(!needValues.get(i).equals(giveValues.get(i))){
                    res=false;
                    break;
                }
            }
        }
        else
            return give.getValue().equals(need.getValue());
        return res;
    }

    //返回表达式运算结果的类型
    public static Ident judgeExpType(Ident l_node, Ident r_node){
        Ident ident;
        if(l_node.getType().equals("float")||r_node.getType().equals("float")){
            ident= new Ident("float");
        }
        else{
            ident= new Ident("int");
        }
        if(l_node.isFinal()&&r_node.isFinal()){
            ident.setFinal(true);
        }
        return ident;
    }

    //得到整数二元运算的结果
    public static ConstantInt getIBinaryRes(ConstantInt left, ConstantInt right, int opcode){
        int leftVal=left.getValue();
        int rightVal=right.getValue();
        int res= switch (opcode){
            case Compare.EQ ->leftVal==rightVal?1:0;
            case Compare.NEQ -> leftVal!=rightVal?1:0;
            case Compare.SLE -> leftVal<=rightVal?1:0;
            case Compare.SLT -> leftVal<rightVal?1:0;
            case Compare.SGE -> leftVal>=rightVal?1:0;
            case Compare.SGT -> leftVal>rightVal?1:0;
            case Opcode.Add -> leftVal+rightVal;
            case Opcode.Sub -> leftVal-rightVal;
            case Opcode.Mul -> leftVal*rightVal;
            case Opcode.Div -> leftVal/rightVal;
            case Opcode.Rem -> leftVal%rightVal;
            case Opcode.Xor -> leftVal^rightVal;
            case Opcode.And -> leftVal&rightVal;
            case Opcode.Or -> leftVal|rightVal;
            default -> throw new IllegalArgumentException("没有这种操作符");
        };
        return left.type.getLlvmContext().getConstInt(32,res);
    }

    //获取浮点计算指令的结果
    public static ConstantFloat getFBinaryRes(ConstantFloat left, ConstantFloat right, int opcode){
        float leftVal=left.getValue();
        float rightVal=right.getValue();
        float res=switch(opcode){
            case Opcode.FAdd -> leftVal+rightVal;
            case Opcode.FSub -> leftVal-rightVal;
            case Opcode.FDiv -> leftVal/rightVal;
            case Opcode.FMUL -> leftVal*rightVal;
            default -> throw new IllegalArgumentException("没有这种操作符");
        };
        return left.type.getLlvmContext().getConstFloat(32,res);
    }

    //获取整数单操作数指令的结果
    public static ConstantInt getIUnaryRes(ConstantInt value, int opcode){
        int val=value.getValue();
        int res=switch (opcode){
            case Opcode.Neg -> -val;
            case Opcode.Not -> val==0?1:0;
            default -> throw new IllegalArgumentException("没有这种操作符");
        };
        return value.getType().getLlvmContext().getConstInt(32,res);
    }

    //得到单元计算表达式的结果
    public static ConstantFloat getFUnaryRes(ConstantFloat value, int opcode){
        float val=value.getValue();
        if(opcode==Opcode.FNeg){
            return value.type.getLlvmContext().getConstFloat(32,-val);
        }
        else
            throw new IllegalArgumentException("不支持此操作符进入方法getFUnaryRes");
    }

    //浮点比较运算
    public static ConstantInt getFCompare(ConstantFloat left, ConstantFloat right, int opcode){
        float leftVal=left.getValue();
        float rightVal=right.getValue();
        boolean res=switch (opcode){
            case Compare.FEQ -> leftVal==rightVal;
            case Compare.FNEQ -> leftVal!=rightVal;
            case Compare.FSGE -> leftVal>=rightVal;
            case Compare.FSGT -> leftVal>rightVal;
            case Compare.SLE -> leftVal<=rightVal;
            case Compare.SLT -> leftVal<rightVal;
            default -> throw new IllegalArgumentException("没有这种操作符");
        };
        return left.type.getLlvmContext().getConstInt(32,res?1:0);
    }

    //判断赋值结构是否正确,以及函数的实参和形参是否匹配,type为0，为普通赋值检查，type为1是函数形参检查
    public static void judgeIdentType(Ident need,Ident give,int type,int level){
        /*当需要的数组实参维数和我提供的数组实参维数相等的时候结构正确
               dimensionList代表此数组的真实各维度的分组数，因此列表长度为此数组维数
               realParams代表实际引用的此数组的各维度的索引，如arr[2][3]，引用arr[1][2]对应{1，2}，引用arr[0]对应{0}，因此长度代表引用了此数组的几个维度
        */
        List<Integer> needDimensionList=need.getDimensionList();
        //实参数组的传参数组本身的维数列表
        List<Integer> giveDimensionList=give.getDimensionList();
        //实参数组索引列表
        List<Integer> realParams=give.getRealParams();
        //实参数组索引的维数个数
        int subSize=realParams.size();
        //实参传递过去的维度维数
        int dimensionNum=giveDimensionList.size()-subSize;
        String needName=need.getName();
        String giveName=give.getName();
        //所需类型是数组且索引处于最后一层或者是单个变量
        if(!need.isArray()||needDimensionList.size()-1==level&&type==0){
            if(dimensionNum!=0)
                throw new IllegalArgumentException("赋值"+need.getName()+"和"+give.getName()+"结构不匹配");
        }
        else{
            if(type==0){
                assignCheck(needDimensionList,giveDimensionList,subSize,needName,giveName,level);
            }
            else{
                paramCheck(needDimensionList,giveDimensionList,subSize,needName,giveName);
            }
        }
    }

    //检查两个数组结构是否相等,所提供的数组索引指向最后一集也可以
    private static void assignCheck(List<Integer> needDimensionList,List<Integer> giveDimensionList,int subSize,String needName,String giveName,int level){
        //若数组的维度与需要的维度不同，报错
        if(needDimensionList.size()-(level+1)!=giveDimensionList.size()-subSize)
            throw new IllegalArgumentException("形参"+needName+"和实参"+giveName+"结构不匹配");
//        //若数组的每一维维数和需要的每一维维数不相同，报错
//        for(int i=level+1,j=subSize;i<needDimensionList.size();i++,j++){
//            if(needDimensionList.get(i)!=giveDimensionList.get(j))
//                throw new IllegalArgumentException("形参"+needName+"和实参"+giveName+"结构不匹配");
//        }
    }

    //检查实参结构是否符合形参
    private static void paramCheck(List<Integer> needDimensionList,List<Integer> giveDimensionList,int subSize,String needName,String giveName){
        //检查实参和形参的传参数组，维度是否匹配
        if(needDimensionList.size()!=giveDimensionList.size()-subSize)
            throw new IllegalArgumentException("形参"+needName+"和实参"+giveName+"结构不匹配");
//        //若数组的第二维开始每一维维数和需要的每一维维数不相同，报错,除非当前维度编译时不可确定
//        for(int i=1,j=subSize;i<needDimensionList.size();i++,j++){
//            int needDim=needDimensionList.get(i);
//            //当need值未-1时，代表当前维数编译时不可求值，跳过
//            if(needDim==-1)
//                continue;
//            if(needDimensionList.get(i)!=giveDimensionList.get(j))
//                throw new IllegalArgumentException("形参"+needName+"和实参"+giveName+"结构不匹配");
//        }
    }

    //判断判断常量/变量为单个值的时候赋值的结构是否正确
    public  static Ident judgeSingleAssign(Ident ident,boolean isFinal,String type,String id){
        //判断结构是否符合
        Ident res=new Ident(type,false,isFinal);
        judgeIdentType(res,ident,0,0);
        res.setName(id);
        if(res.isFinal()|| GlobalStore.symbolTable.isIdentGlobal())
            res.setValue(Tool.getIdentValue(ident));
        return res;
    }

    //补全数组的值
    public static void fillArray(Ident ident,List<Integer> dimensionList,String id,String type){
        if(ident.isArray()){
            int num=Tool.getGroupSize(dimensionList,-1);
            List<String> values=ident.getValues();
            if(values.size()>num)
                throw new IllegalArgumentException("请检查数组"+id+"赋值结构,不可以多赋值");
            while(values.size()<num){
                values.add(type.equals("int")?"0":"0.0");
            }
        }
    }

    //全局标识符初始化中引用的数组的具体值
    public static String getArraySpecialValue(Ident ident,List<Integer> indices){
        int index=0;
        List<Integer> dimensionList=ident.getDimensionList();
        int i;
        for(i=0;i<indices.size()-1;i++){
            index+=indices.get(i)*getGroupSize(dimensionList,i);
        }
        index+=indices.get(i);
        return ident.getValues().get(index);
    }

    public static int getInnerGroupNum(List<Integer> list,int level){
        int size=list.size();
        int res=1;
        for(int i=level+1;i<size-1;i++){
            res*=list.get(i);
        }
        return res;
    }

    //获取维度为level的中的分组的大小，包括所有往后的维度，如arr[2][3][4],level为0的时候，此函数的返回值为12，即3*4
    public static int getGroupSize(List<Integer> list, int level){
        int size=list.size();
        int res=1;
        for(int i=level+1;i<size;i++)
            res*=list.get(i);
        return res;
    }

    //判断level是否合理的函数，并返回groupNum和groupSize的结果
    public static int[] checkLevelReasonable(List<Integer> dimensionList,String id,int level){
        //输出结果，第一个是groupNum，第二个是groupSize
        int[] res=new int[2];
        /*判断当前维数是否超出预期，
                arr[][]是二维，则他的dimensionList只能得到索引为0和1(level为0和1，第一和二个维度)的元素，且此函数的level从零开始，因此如果在list中获取不到level下标对应的值，就代表当前level超出了所有数据的维度范围
         */
        if(dimensionList.size()==level){
            throw new IllegalArgumentException("请注意数组"+id+"的结构");
        }
        /*当下一个维度的在dimensionList取不到的时候，说明当前已经是数组的最后一个维度，此时访问到的应该全部是数值，而不包含{}，因此groupNum=0，groupSize则是dimensionList下标为当前维度的对应值
            当下一个维度在dimensionList取的到的时候，说明还有维度可以访问，此时访问的所有上下文既可以是数值，也可以是包含{}的一组数值，由于可能还有很多为多没有访问，因此groupNum是dimensionList下标为当前维度的对应值，groupSize则是当前分组的含有的元素大小（包括往后所有维度）
                    比如arr[2][3][4],level为2的时候，取不到dimensionList下标为level+1的对应值（dimensionList中含有的下表为0，1，2），因此在访问最后一个维度，groupNum=0，groupSize是4
                    比如arr[2][3][4],level为0的时候，dimensionList下标为level+1的对应值能够取到，代表往后还有其他的维度，则groupNum是2，groupSize是12（3*4）
         */
        if(dimensionList.size()>level+1){
            res[0]=dimensionList.get(level);
            res[1]=Tool.getGroupSize(dimensionList,level);
        }
        else{
            res[1]=dimensionList.get(level);
        }
        return res;
    }

    //默认初始化全局数值变量
    public static void initialArray(Ident ident,int level){
        List<String> v=ident.getValues();
        if(v==null)
            v=new ArrayList<>();
        String type=ident.getType();
        int time=Tool.getGroupSize(ident.getDimensionList(),level);
        for(int i=0;i<time;i++){
            if(type.equals("int"))
                v.add("0");
            else
                v.add("0.0");
        }
    }

    public static boolean checkLayerFinal(Ident ident){
        boolean res=false;
        if(ident.isArray()){
            if(ident.getDimensionList().size()-ident.getRealParams().size()==0)
                res=true;
        }
        else
            res=true;
        return res;
    }

    //从某个标识符取值，返回值为空的时候代表此标识符为变量，编译时不确定
    public static String getIdentValue(Ident ident){
        if(ident.isArray()){
            List<String> values=ident.getValues();
            if(values==null)
                return null;
            List<Integer> realParams=ident.getRealParams();
            List<Integer> dimensionList=ident.getDimensionList();
            int index=realParamsSize(dimensionList,realParams);
            if(index>=values.size()||index<0)
                return null;
            return values.get(index);
        }
        else
            return ident.getValue();
    }

    //双操作数情况的算数运算，用于声明数组时[]内的值的检查
    public static Ident calculateTwoNum(Ident l_node,Ident r_node,String op){
        Ident res=judgeExpType(l_node,r_node);
        //检查左右结构
        if(!checkLayerFinal(l_node)||!checkLayerFinal(r_node))
            throw new IllegalArgumentException("运算时，数组引用需要取到最后一个维度");
        float f;
        String l_value=getIdentValue(l_node);
        String r_value=getIdentValue(r_node);
        //非常量,或者不在常量函数（若有参数也都是常量）中,不再全局标识符初始化不运算
        if(l_value==null||r_value==null||l_value.isEmpty()||r_value.isEmpty())
            return res;
        switch (op){
            case "+":
                f=Float.parseFloat(l_value)+Float.parseFloat(r_value);
                break;
            case "-":
                f=Float.parseFloat(l_value)-Float.parseFloat(r_value);
                break;
            case "*":
                f=Float.parseFloat(l_value)*Float.parseFloat(r_value);
                break;
            case "/":
                f=Float.parseFloat(l_value)/Float.parseFloat(r_value);
                break;
            case "%":
                f=Float.parseFloat(l_value)%Float.parseFloat(r_value);
                break;
            default:
                throw new IllegalArgumentException("没有此运算符："+op);
        }
        if(res.getType().equals("int"))
            res.setValue(String.valueOf((int) f));
        else
            res.setValue(String.valueOf(f));
        res.setFinal(true);
        return res;
    }

    public static Ident calculateOneNum(Ident node,String op){
        Ident res=new Ident(node.getType(),false,node.isFinal());
        res.setValue(getIdentValue(node));
        if(res.getValue()==null||res.getValue().isEmpty())
            return res;
        res.setFinal(node.isFinal());
        String value=res.getValue();
        switch(op){
            case "+":
                res.setValue(String.valueOf((res.getType().equals("int")?Integer.parseInt(value):Float.parseFloat(value))));
                break;
            case "-":
                String a;
                if(res.getType().equals("int"))
                    a=String.valueOf(-Integer.parseInt(value));
                else
                    a=String.valueOf(-Float.parseFloat(value));
                res.setValue(a);
                break;
            case "!":
                res.setValue(String.valueOf(!Boolean.parseBoolean(res.getValue())));
                break;
            default:
                throw new IllegalArgumentException("没有此运算符："+op);
        }
        res.setFinal(true);
        return res;
    }

    //检查访问当前节点前，正在遍历的分组内元素的数量，若不满足分组大小要求则补零，返回检查访问当前节点前已经遍历了的分组数量
    public static int checkSize(List<String> v,String type,int groupSize,int num,int size){
        //当分组内值没有达到要求数值数的时候，自动补零
        while (num<groupSize){
            v.add(type.equals("int")?"0":"0.0");
            num++;
        }
        size++;
        return size;
    }

    //返回当前关系表达式的结果
    public static Ident judgeRelExp(Ident l_node,Ident r_node,String op){
        Ident res=new Ident("int");
        String l_value=getIdentValue(l_node);
        String r_value=getIdentValue(r_node);
        if(l_value==null||r_value==null||l_value.isEmpty()||r_value.isEmpty()){
            return res;
        }
        if(l_node.isFinal()&&r_node.isFinal())
            res.setFinal(true);
        boolean compare;
        switch (op){
            case "<":
                compare=Float.parseFloat(l_value)<Float.parseFloat(r_value);
                break;
            case ">":
                compare=Float.parseFloat(l_value)>Float.parseFloat(r_value);
                break;
            case ">=":
                compare=Float.parseFloat(l_value)>=Float.parseFloat(r_value);
                break;
            case "<=":
                compare=Float.parseFloat(l_value)<=Float.parseFloat(r_value);
                break;
            case "==":
                compare=Float.parseFloat(l_value)==Float.parseFloat(r_value);
                break;
            case "!=":
                compare=Float.parseFloat(l_value)!=Float.parseFloat(r_value);
                break;
            case "&&":
                compare=Float.parseFloat(l_value)>0&&Float.parseFloat(r_value)>0;
                break;
            case "||":
                compare=Float.parseFloat(l_value)>0||Float.parseFloat(r_value)>0;
                break;
            default:
                throw new IllegalArgumentException("没有此运算符："+op);
        }
        res.setValue(compare?"1":"0");
        return res;
    }

    //局部数组的地址放在ssa映射表中，不用更新地址
    public static boolean judgeIsArray(Value value){
        LLVMType type=value.getType();
        return type instanceof PointerType;
    }
}
