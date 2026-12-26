wait_key_press
        .block
wait_space_pressed
        cmp keycode
        bne wait_space_pressed
wait_space_released    
        cmp keycode
        beq wait_space_released
        rts
        .bend
