package com.citytexi.pushlog.preview.navigation

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.citytexi.pushlog.preview.component.loadingContentPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogActionButtonPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogActionableCalloutPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogActionablePageBannerPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogAlertDialogPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogBadgePreviewEntry
import com.citytexi.pushlog.preview.component.pushlogBottomSheetPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogCalloutPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogCardNumberInputPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogCheckboxGroupPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogCheckboxPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogCheckmarkPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogChipPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogContextualFloatingButtonPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogDialogPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogDismissibleCalloutPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogDismissiblePageBannerPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogFieldLabelPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogFieldPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogHelpBubblePreviewEntry
import com.citytexi.pushlog.preview.component.pushlogInputButtonPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogMannerTempBadgePreviewEntry
import com.citytexi.pushlog.preview.component.pushlogMannerTempPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogMenuSheetPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogMultiSelectPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogNotificationBadgeBoxPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogNotificationBadgePreviewEntry
import com.citytexi.pushlog.preview.component.pushlogPageBannerPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogPopoverPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogProgressCirclePreviewEntry
import com.citytexi.pushlog.preview.component.pushlogQuantityPickerPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogRadioGroupPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogRadioPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogRadiomarkPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogRangeSliderPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogResidentNumberInputPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogResultSectionPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogSearchInputPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogSegmentedControlPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogSelectBoxGroupPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogSelectBoxPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogSelectPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogSkeletonPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogSliderPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogSnackbarHostPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogSwitchPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogSwitchmarkPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogTextAreaPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogTextInputPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogTimePickerPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogWheelPickerColumnPreviewEntry
import com.citytexi.pushlog.preview.component.pushlogWheelPickerPreviewEntry
import com.citytexi.pushlog.preview.foundation.colorPreviewEntry
import com.citytexi.pushlog.preview.foundation.materialPreviewEntry
import com.citytexi.pushlog.preview.foundation.shapePreviewEntry
import com.citytexi.pushlog.preview.foundation.typographyPreviewEntry
import com.citytexi.pushlog.preview.home.previewHomeEntry

/**
 * Registers every preview screen. Not composable, so `PreviewEntryProviderTest` builds it on the JVM
 * and catches a catalog key that was never registered here.
 */
fun previewEntryProvider(
    onOpen: (NavKey) -> Unit,
    onBack: () -> Unit,
): (NavKey) -> NavEntry<NavKey> =
    entryProvider {
        previewHomeEntry(onOpen)
        colorPreviewEntry(onBack)
        typographyPreviewEntry(onBack)
        shapePreviewEntry(onBack)
        materialPreviewEntry(onBack)
        pushlogActionButtonPreviewEntry(onBack)
        pushlogChipPreviewEntry(onBack)
        pushlogCheckmarkPreviewEntry(onBack)
        pushlogCheckboxPreviewEntry(onBack)
        pushlogCheckboxGroupPreviewEntry(onBack)
        pushlogRadiomarkPreviewEntry(onBack)
        pushlogRadioPreviewEntry(onBack)
        pushlogRadioGroupPreviewEntry(onBack)
        pushlogSwitchmarkPreviewEntry(onBack)
        pushlogSwitchPreviewEntry(onBack)
        pushlogSegmentedControlPreviewEntry(onBack)
        pushlogSelectBoxPreviewEntry(onBack)
        pushlogSelectBoxGroupPreviewEntry(onBack)
        pushlogContextualFloatingButtonPreviewEntry(onBack)
        pushlogFieldLabelPreviewEntry(onBack)
        pushlogFieldPreviewEntry(onBack)
        pushlogTextInputPreviewEntry(onBack)
        pushlogSearchInputPreviewEntry(onBack)
        pushlogInputButtonPreviewEntry(onBack)
        pushlogSelectPreviewEntry(onBack)
        pushlogMultiSelectPreviewEntry(onBack)
        pushlogResidentNumberInputPreviewEntry(onBack)
        pushlogCardNumberInputPreviewEntry(onBack)
        pushlogTextAreaPreviewEntry(onBack)
        pushlogQuantityPickerPreviewEntry(onBack)
        pushlogSliderPreviewEntry(onBack)
        pushlogRangeSliderPreviewEntry(onBack)
        pushlogWheelPickerPreviewEntry(onBack)
        pushlogWheelPickerColumnPreviewEntry(onBack)
        pushlogTimePickerPreviewEntry(onBack)
        pushlogBottomSheetPreviewEntry(onBack)
        pushlogMenuSheetPreviewEntry(onBack)
        pushlogPopoverPreviewEntry(onBack)
        pushlogHelpBubblePreviewEntry(onBack)
        pushlogSnackbarHostPreviewEntry(onBack)
        pushlogDialogPreviewEntry(onBack)
        pushlogAlertDialogPreviewEntry(onBack)
        pushlogBadgePreviewEntry(onBack)
        pushlogNotificationBadgePreviewEntry(onBack)
        pushlogNotificationBadgeBoxPreviewEntry(onBack)
        pushlogMannerTempPreviewEntry(onBack)
        pushlogMannerTempBadgePreviewEntry(onBack)
        pushlogProgressCirclePreviewEntry(onBack)
        pushlogSkeletonPreviewEntry(onBack)
        pushlogResultSectionPreviewEntry(onBack)
        pushlogCalloutPreviewEntry(onBack)
        pushlogActionableCalloutPreviewEntry(onBack)
        pushlogDismissibleCalloutPreviewEntry(onBack)
        pushlogPageBannerPreviewEntry(onBack)
        pushlogActionablePageBannerPreviewEntry(onBack)
        pushlogDismissiblePageBannerPreviewEntry(onBack)
        loadingContentPreviewEntry(onBack)
    }
