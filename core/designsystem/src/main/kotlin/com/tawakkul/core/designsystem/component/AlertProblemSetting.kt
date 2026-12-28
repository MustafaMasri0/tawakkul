package com.tawakkul.core.designsystem.component

import com.tawakkul.core.model.AlertProblem

val AlertProblem.setting: PhoneSetting?
    get() = when (this) {
        AlertProblem.Notifications, AlertProblem.SomeNotifications -> PhoneSetting.Notifications
        AlertProblem.Battery, AlertProblem.Missed -> PhoneSetting.App
        AlertProblem.ExactAlarms -> PhoneSetting.ExactAlarms
        AlertProblem.AlarmVolume -> PhoneSetting.Sound
        AlertProblem.NoneOn, AlertProblem.City, AlertProblem.Clock -> null
    }
