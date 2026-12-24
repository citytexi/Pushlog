package com.citytexi.pushlog.preview.component

import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant

internal val PageBannerSolidVariants = PushlogPageBannerVariant.entries.filter { it.name.endsWith("_SOLID") }

/** The variants on a pale surface. MAGIC has no solid form, so it sits here. */
internal val PageBannerWeakVariants = PushlogPageBannerVariant.entries - PageBannerSolidVariants.toSet()

/** How many of [PageBannerWeakVariants] fit in one 320x470 preview at 2x font. */
internal const val PAGE_BANNER_WEAK_PER_PREVIEW = 3
