package com.citytexi.pushlog.core.designsystem.component.mannertemp

import java.math.BigDecimal

/** 로캘과 관계없이 소수점은 `.`이고 지수를 쓰지 않는다. 유한한 값만 받는다. */
internal fun mannerTempText(temperature: Double): String {
    // -0.0도 여기에 걸린다. 낮은 API의 stripTrailingZeros는 0을 0.0으로 남길 수 있다.
    val number = if (temperature == 0.0) "0" else BigDecimal(temperature.toString()).stripTrailingZeros().toPlainString()
    return "$number°C"
}
