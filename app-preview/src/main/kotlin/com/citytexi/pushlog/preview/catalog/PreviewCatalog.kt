package com.citytexi.pushlog.preview.catalog

import com.citytexi.pushlog.preview.component.LoadingContentPreviewKey
import com.citytexi.pushlog.preview.component.PushlogActionButtonPreviewKey
import com.citytexi.pushlog.preview.component.PushlogActionableCalloutPreviewKey
import com.citytexi.pushlog.preview.component.PushlogActionablePageBannerPreviewKey
import com.citytexi.pushlog.preview.component.PushlogAlertDialogPreviewKey
import com.citytexi.pushlog.preview.component.PushlogBadgePreviewKey
import com.citytexi.pushlog.preview.component.PushlogBottomSheetPreviewKey
import com.citytexi.pushlog.preview.component.PushlogCalloutPreviewKey
import com.citytexi.pushlog.preview.component.PushlogCardNumberInputPreviewKey
import com.citytexi.pushlog.preview.component.PushlogCheckboxGroupPreviewKey
import com.citytexi.pushlog.preview.component.PushlogCheckboxPreviewKey
import com.citytexi.pushlog.preview.component.PushlogCheckmarkPreviewKey
import com.citytexi.pushlog.preview.component.PushlogChipPreviewKey
import com.citytexi.pushlog.preview.component.PushlogContextualFloatingButtonPreviewKey
import com.citytexi.pushlog.preview.component.PushlogDialogPreviewKey
import com.citytexi.pushlog.preview.component.PushlogDismissibleCalloutPreviewKey
import com.citytexi.pushlog.preview.component.PushlogDismissiblePageBannerPreviewKey
import com.citytexi.pushlog.preview.component.PushlogFieldLabelPreviewKey
import com.citytexi.pushlog.preview.component.PushlogFieldPreviewKey
import com.citytexi.pushlog.preview.component.PushlogHelpBubblePreviewKey
import com.citytexi.pushlog.preview.component.PushlogInputButtonPreviewKey
import com.citytexi.pushlog.preview.component.PushlogMannerTempBadgePreviewKey
import com.citytexi.pushlog.preview.component.PushlogMannerTempPreviewKey
import com.citytexi.pushlog.preview.component.PushlogMenuSheetPreviewKey
import com.citytexi.pushlog.preview.component.PushlogMultiSelectPreviewKey
import com.citytexi.pushlog.preview.component.PushlogNotificationBadgeBoxPreviewKey
import com.citytexi.pushlog.preview.component.PushlogNotificationBadgePreviewKey
import com.citytexi.pushlog.preview.component.PushlogPageBannerPreviewKey
import com.citytexi.pushlog.preview.component.PushlogPopoverPreviewKey
import com.citytexi.pushlog.preview.component.PushlogProgressCirclePreviewKey
import com.citytexi.pushlog.preview.component.PushlogQuantityPickerPreviewKey
import com.citytexi.pushlog.preview.component.PushlogRadioGroupPreviewKey
import com.citytexi.pushlog.preview.component.PushlogRadioPreviewKey
import com.citytexi.pushlog.preview.component.PushlogRadiomarkPreviewKey
import com.citytexi.pushlog.preview.component.PushlogRangeSliderPreviewKey
import com.citytexi.pushlog.preview.component.PushlogResidentNumberInputPreviewKey
import com.citytexi.pushlog.preview.component.PushlogResultSectionPreviewKey
import com.citytexi.pushlog.preview.component.PushlogSearchInputPreviewKey
import com.citytexi.pushlog.preview.component.PushlogSegmentedControlPreviewKey
import com.citytexi.pushlog.preview.component.PushlogSelectBoxGroupPreviewKey
import com.citytexi.pushlog.preview.component.PushlogSelectBoxPreviewKey
import com.citytexi.pushlog.preview.component.PushlogSelectPreviewKey
import com.citytexi.pushlog.preview.component.PushlogSkeletonPreviewKey
import com.citytexi.pushlog.preview.component.PushlogSliderPreviewKey
import com.citytexi.pushlog.preview.component.PushlogSnackbarHostPreviewKey
import com.citytexi.pushlog.preview.component.PushlogSwitchPreviewKey
import com.citytexi.pushlog.preview.component.PushlogSwitchmarkPreviewKey
import com.citytexi.pushlog.preview.component.PushlogTextAreaPreviewKey
import com.citytexi.pushlog.preview.component.PushlogTextInputPreviewKey
import com.citytexi.pushlog.preview.component.PushlogTimePickerPreviewKey
import com.citytexi.pushlog.preview.component.PushlogWheelPickerColumnPreviewKey
import com.citytexi.pushlog.preview.component.PushlogWheelPickerPreviewKey
import com.citytexi.pushlog.preview.foundation.ColorPreviewKey
import com.citytexi.pushlog.preview.foundation.MaterialPreviewKey
import com.citytexi.pushlog.preview.foundation.ShapePreviewKey
import com.citytexi.pushlog.preview.foundation.TypographyPreviewKey

/** Screens listed on the home, in display order within each [PreviewCategory]. */
val previewCatalog: List<PreviewCatalogItem> =
    listOf(
        PreviewCatalogItem(PreviewCategory.FOUNDATION, "Color", ColorPreviewKey),
        PreviewCatalogItem(PreviewCategory.FOUNDATION, "Typography", TypographyPreviewKey),
        PreviewCatalogItem(PreviewCategory.FOUNDATION, "Shape", ShapePreviewKey),
        PreviewCatalogItem(PreviewCategory.FOUNDATION, "Material", MaterialPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogActionButton", PushlogActionButtonPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogChip", PushlogChipPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogCheckmark", PushlogCheckmarkPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogCheckbox", PushlogCheckboxPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogCheckboxGroup", PushlogCheckboxGroupPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogRadiomark", PushlogRadiomarkPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogRadio", PushlogRadioPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogRadioGroup", PushlogRadioGroupPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogSwitchmark", PushlogSwitchmarkPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogSwitch", PushlogSwitchPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogSegmentedControl", PushlogSegmentedControlPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogSelectBox", PushlogSelectBoxPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogSelectBoxGroup", PushlogSelectBoxGroupPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogContextualFloatingButton", PushlogContextualFloatingButtonPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogFieldLabel", PushlogFieldLabelPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogField", PushlogFieldPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogTextInput", PushlogTextInputPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogTextArea", PushlogTextAreaPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogSearchInput", PushlogSearchInputPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogInputButton", PushlogInputButtonPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogSelect", PushlogSelectPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogMultiSelect", PushlogMultiSelectPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogResidentNumberInput", PushlogResidentNumberInputPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogCardNumberInput", PushlogCardNumberInputPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogQuantityPicker", PushlogQuantityPickerPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogSlider", PushlogSliderPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogRangeSlider", PushlogRangeSliderPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogWheelPicker", PushlogWheelPickerPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogWheelPickerColumn", PushlogWheelPickerColumnPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogTimePicker", PushlogTimePickerPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogBottomSheet", PushlogBottomSheetPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogMenuSheet", PushlogMenuSheetPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogPopover", PushlogPopoverPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogHelpBubble", PushlogHelpBubblePreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogSnackbarHost", PushlogSnackbarHostPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogDialog", PushlogDialogPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogAlertDialog", PushlogAlertDialogPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogBadge", PushlogBadgePreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogNotificationBadge", PushlogNotificationBadgePreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogNotificationBadgeBox", PushlogNotificationBadgeBoxPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogMannerTemp", PushlogMannerTempPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogMannerTempBadge", PushlogMannerTempBadgePreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogProgressCircle", PushlogProgressCirclePreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogSkeleton", PushlogSkeletonPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogResultSection", PushlogResultSectionPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogCallout", PushlogCalloutPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogActionableCallout", PushlogActionableCalloutPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogDismissibleCallout", PushlogDismissibleCalloutPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogPageBanner", PushlogPageBannerPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogActionablePageBanner", PushlogActionablePageBannerPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "PushlogDismissiblePageBanner", PushlogDismissiblePageBannerPreviewKey),
        PreviewCatalogItem(PreviewCategory.COMPONENT, "LoadingContent", LoadingContentPreviewKey),
    )
