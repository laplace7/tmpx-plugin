        *= $0801

        .include "includes/basicheader.inc"
        .include "includes/defines.inc"
        .include "includes/memory.inc"

main    .block
        jsr init_mult_table

        #setxy s_mult_table_low
        jsr puts
        #set16 zp0lo, mult_table_low
        jsr print_mult_table

        #setxy s_mult_table_hi
        jsr puts
        #set16 zp0lo, mult_table_hi
        jsr print_mult_table

        #setxy s_number
        jsr puts
        #set16 zp0lo, n1
        jsr read_number

        #setxy s_number
        jsr puts
        #set16 zp0lo, n2
        jsr read_number

        #set16 zp0lo, n1
        jsr print_number
        lda #"*"
        jsr putchar
        #set16 zp0lo, n2
        jsr print_number
        lda #"="
        jsr putchar

        #set16 zp0lo, n1
        #set16 zp1lo, n2
        #set16 zp2lo, result
        jsr multiply

        #set16 zp0lo, result
        jsr print_number

        rts
        .bend

debug_print_input
        .block
loop    jsr GETIN
        beq loop
        jsr print_hex4
        jmp loop
        .bend


        .include "io/puts.inc"
        .include "io/print.inc"
        .include "number.asm"
        .include "mult.asm"

s_mult_table_low .text "mult table 1. stelle:{return}{null}"
s_mult_table_hi .text "mult table 2. stelle:{return}{null}"
s_number .text "number? {null}"


