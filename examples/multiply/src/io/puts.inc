puts    .block
        stx zp0lo
        sty zp0hi
        ldy #0
        beq end_loop
next
        jsr putchar
        iny
end_loop
        lda (zp0lo), y
        bne next
done
        rts
        .bend

