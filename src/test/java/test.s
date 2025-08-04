.section .text
.global defn
defn:
.Lentry_defn:
	addi sp,sp,-48
	sd ra,40(sp)
	sd s0,32(sp)
	addi s0,sp,32
.LendBlock_defn:
	li a0,4
	ld s0,32(sp)
	ld ra,40(sp)
	addi sp,sp,48
	ret 
.global main
main:
.Lentry_main:
	addi sp,sp,-48
	sd ra,40(sp)
	sd s0,32(sp)
	addi s0,sp,32
	call defn
	mv t0,a0
.LendBlock_main:
	mv a0,t0
	ld s0,32(sp)
	ld ra,40(sp)
	addi sp,sp,48
	ret 
