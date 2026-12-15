// coverage:ignore-file
// GENERATED CODE - DO NOT MODIFY BY HAND
// ignore_for_file: type=lint
// ignore_for_file: unused_element, deprecated_member_use, deprecated_member_use_from_same_package, use_function_type_syntax_for_parameters, unnecessary_const, avoid_init_to_null, invalid_override_different_default_values_named, prefer_expression_function_bodies, annotate_overrides, invalid_annotation_target, unnecessary_question_mark

part of 'habit.dart';

// **************************************************************************
// FreezedGenerator
// **************************************************************************

T _$identity<T>(T value) => value;

final _privateConstructorUsedError = UnsupportedError(
    'It seems like you constructed your class using `MyClass._()`. This constructor is only meant to be used by freezed and you are not supposed to need it nor use it.\nPlease check the documentation here for more information: https://github.com/rrousselGit/freezed#adding-getters-and-methods-to-our-models');

Habit _$HabitFromJson(Map<String, dynamic> json) {
  return _Habit.fromJson(json);
}

/// @nodoc
mixin _$Habit {
  String get id => throw _privateConstructorUsedError;
  String get title => throw _privateConstructorUsedError;
  String get description => throw _privateConstructorUsedError;
  String get icon => throw _privateConstructorUsedError;
  HabitColor get color => throw _privateConstructorUsedError;
  HabitFrequency get frequency => throw _privateConstructorUsedError;
  HabitType get habitType => throw _privateConstructorUsedError;
  HabitMode get mode => throw _privateConstructorUsedError;
  String get customUnit => throw _privateConstructorUsedError;
  int get amountPerTap => throw _privateConstructorUsedError;
  bool get hasDailyGoal => throw _privateConstructorUsedError;
  int get targetCount => throw _privateConstructorUsedError;
  DateTime get createdAt => throw _privateConstructorUsedError;
  DateTime get updatedAt => throw _privateConstructorUsedError;
  bool get isArchived => throw _privateConstructorUsedError;
  String? get reminderTime => throw _privateConstructorUsedError;
  bool get isReminderEnabled => throw _privateConstructorUsedError;
  bool get alarmEnabled => throw _privateConstructorUsedError;
  String? get alarmSoundUri => throw _privateConstructorUsedError;
  String get scheduleType => throw _privateConstructorUsedError;
  int get scheduleTargetCount => throw _privateConstructorUsedError;
  int get scheduleIntervalDays => throw _privateConstructorUsedError;
  int get scheduleWeekdaysMask => throw _privateConstructorUsedError;
  int? get scheduleEffectiveFromEpochDay => throw _privateConstructorUsedError;

  /// Serializes this Habit to a JSON map.
  Map<String, dynamic> toJson() => throw _privateConstructorUsedError;

  /// Create a copy of Habit
  /// with the given fields replaced by the non-null parameter values.
  @JsonKey(includeFromJson: false, includeToJson: false)
  $HabitCopyWith<Habit> get copyWith => throw _privateConstructorUsedError;
}

/// @nodoc
abstract class $HabitCopyWith<$Res> {
  factory $HabitCopyWith(Habit value, $Res Function(Habit) then) =
      _$HabitCopyWithImpl<$Res, Habit>;
  @useResult
  $Res call(
      {String id,
      String title,
      String description,
      String icon,
      HabitColor color,
      HabitFrequency frequency,
      HabitType habitType,
      HabitMode mode,
      String customUnit,
      int amountPerTap,
      bool hasDailyGoal,
      int targetCount,
      DateTime createdAt,
      DateTime updatedAt,
      bool isArchived,
      String? reminderTime,
      bool isReminderEnabled,
      bool alarmEnabled,
      String? alarmSoundUri,
      String scheduleType,
      int scheduleTargetCount,
      int scheduleIntervalDays,
      int scheduleWeekdaysMask,
      int? scheduleEffectiveFromEpochDay});
}

/// @nodoc
class _$HabitCopyWithImpl<$Res, $Val extends Habit>
    implements $HabitCopyWith<$Res> {
  _$HabitCopyWithImpl(this._value, this._then);

  // ignore: unused_field
  final $Val _value;
  // ignore: unused_field
  final $Res Function($Val) _then;

  /// Create a copy of Habit
  /// with the given fields replaced by the non-null parameter values.
  @pragma('vm:prefer-inline')
  @override
  $Res call({
    Object? id = null,
    Object? title = null,
    Object? description = null,
    Object? icon = null,
    Object? color = null,
    Object? frequency = null,
    Object? habitType = null,
    Object? mode = null,
    Object? customUnit = null,
    Object? amountPerTap = null,
    Object? hasDailyGoal = null,
    Object? targetCount = null,
    Object? createdAt = null,
    Object? updatedAt = null,
    Object? isArchived = null,
    Object? reminderTime = freezed,
    Object? isReminderEnabled = null,
    Object? alarmEnabled = null,
    Object? alarmSoundUri = freezed,
    Object? scheduleType = null,
    Object? scheduleTargetCount = null,
    Object? scheduleIntervalDays = null,
    Object? scheduleWeekdaysMask = null,
    Object? scheduleEffectiveFromEpochDay = freezed,
  }) {
    return _then(_value.copyWith(
      id: null == id
          ? _value.id
          : id // ignore: cast_nullable_to_non_nullable
              as String,
      title: null == title
          ? _value.title
          : title // ignore: cast_nullable_to_non_nullable
              as String,
      description: null == description
          ? _value.description
          : description // ignore: cast_nullable_to_non_nullable
              as String,
      icon: null == icon
          ? _value.icon
          : icon // ignore: cast_nullable_to_non_nullable
              as String,
      color: null == color
          ? _value.color
          : color // ignore: cast_nullable_to_non_nullable
              as HabitColor,
      frequency: null == frequency
          ? _value.frequency
          : frequency // ignore: cast_nullable_to_non_nullable
              as HabitFrequency,
      habitType: null == habitType
          ? _value.habitType
          : habitType // ignore: cast_nullable_to_non_nullable
              as HabitType,
      mode: null == mode
          ? _value.mode
          : mode // ignore: cast_nullable_to_non_nullable
              as HabitMode,
      customUnit: null == customUnit
          ? _value.customUnit
          : customUnit // ignore: cast_nullable_to_non_nullable
              as String,
      amountPerTap: null == amountPerTap
          ? _value.amountPerTap
          : amountPerTap // ignore: cast_nullable_to_non_nullable
              as int,
      hasDailyGoal: null == hasDailyGoal
          ? _value.hasDailyGoal
          : hasDailyGoal // ignore: cast_nullable_to_non_nullable
              as bool,
      targetCount: null == targetCount
          ? _value.targetCount
          : targetCount // ignore: cast_nullable_to_non_nullable
              as int,
      createdAt: null == createdAt
          ? _value.createdAt
          : createdAt // ignore: cast_nullable_to_non_nullable
              as DateTime,
      updatedAt: null == updatedAt
          ? _value.updatedAt
          : updatedAt // ignore: cast_nullable_to_non_nullable
              as DateTime,
      isArchived: null == isArchived
          ? _value.isArchived
          : isArchived // ignore: cast_nullable_to_non_nullable
              as bool,
      reminderTime: freezed == reminderTime
          ? _value.reminderTime
          : reminderTime // ignore: cast_nullable_to_non_nullable
              as String?,
      isReminderEnabled: null == isReminderEnabled
          ? _value.isReminderEnabled
          : isReminderEnabled // ignore: cast_nullable_to_non_nullable
              as bool,
      alarmEnabled: null == alarmEnabled
          ? _value.alarmEnabled
          : alarmEnabled // ignore: cast_nullable_to_non_nullable
              as bool,
      alarmSoundUri: freezed == alarmSoundUri
          ? _value.alarmSoundUri
          : alarmSoundUri // ignore: cast_nullable_to_non_nullable
              as String?,
      scheduleType: null == scheduleType
          ? _value.scheduleType
          : scheduleType // ignore: cast_nullable_to_non_nullable
              as String,
      scheduleTargetCount: null == scheduleTargetCount
          ? _value.scheduleTargetCount
          : scheduleTargetCount // ignore: cast_nullable_to_non_nullable
              as int,
      scheduleIntervalDays: null == scheduleIntervalDays
          ? _value.scheduleIntervalDays
          : scheduleIntervalDays // ignore: cast_nullable_to_non_nullable
              as int,
      scheduleWeekdaysMask: null == scheduleWeekdaysMask
          ? _value.scheduleWeekdaysMask
          : scheduleWeekdaysMask // ignore: cast_nullable_to_non_nullable
              as int,
      scheduleEffectiveFromEpochDay: freezed == scheduleEffectiveFromEpochDay
          ? _value.scheduleEffectiveFromEpochDay
          : scheduleEffectiveFromEpochDay // ignore: cast_nullable_to_non_nullable
              as int?,
    ) as $Val);
  }
}

/// @nodoc
abstract class _$$HabitImplCopyWith<$Res> implements $HabitCopyWith<$Res> {
  factory _$$HabitImplCopyWith(
          _$HabitImpl value, $Res Function(_$HabitImpl) then) =
      __$$HabitImplCopyWithImpl<$Res>;
  @override
  @useResult
  $Res call(
      {String id,
      String title,
      String description,
      String icon,
      HabitColor color,
      HabitFrequency frequency,
      HabitType habitType,
      HabitMode mode,
      String customUnit,
      int amountPerTap,
      bool hasDailyGoal,
      int targetCount,
      DateTime createdAt,
      DateTime updatedAt,
      bool isArchived,
      String? reminderTime,
      bool isReminderEnabled,
      bool alarmEnabled,
      String? alarmSoundUri,
      String scheduleType,
      int scheduleTargetCount,
      int scheduleIntervalDays,
      int scheduleWeekdaysMask,
      int? scheduleEffectiveFromEpochDay});
}

/// @nodoc
class __$$HabitImplCopyWithImpl<$Res>
    extends _$HabitCopyWithImpl<$Res, _$HabitImpl>
    implements _$$HabitImplCopyWith<$Res> {
  __$$HabitImplCopyWithImpl(
      _$HabitImpl _value, $Res Function(_$HabitImpl) _then)
      : super(_value, _then);

  /// Create a copy of Habit
  /// with the given fields replaced by the non-null parameter values.
  @pragma('vm:prefer-inline')
  @override
  $Res call({
    Object? id = null,
    Object? title = null,
    Object? description = null,
    Object? icon = null,
    Object? color = null,
    Object? frequency = null,
    Object? habitType = null,
    Object? mode = null,
    Object? customUnit = null,
    Object? amountPerTap = null,
    Object? hasDailyGoal = null,
    Object? targetCount = null,
    Object? createdAt = null,
    Object? updatedAt = null,
    Object? isArchived = null,
    Object? reminderTime = freezed,
    Object? isReminderEnabled = null,
    Object? alarmEnabled = null,
    Object? alarmSoundUri = freezed,
    Object? scheduleType = null,
    Object? scheduleTargetCount = null,
    Object? scheduleIntervalDays = null,
    Object? scheduleWeekdaysMask = null,
    Object? scheduleEffectiveFromEpochDay = freezed,
  }) {
    return _then(_$HabitImpl(
      id: null == id
          ? _value.id
          : id // ignore: cast_nullable_to_non_nullable
              as String,
      title: null == title
          ? _value.title
          : title // ignore: cast_nullable_to_non_nullable
              as String,
      description: null == description
          ? _value.description
          : description // ignore: cast_nullable_to_non_nullable
              as String,
      icon: null == icon
          ? _value.icon
          : icon // ignore: cast_nullable_to_non_nullable
              as String,
      color: null == color
          ? _value.color
          : color // ignore: cast_nullable_to_non_nullable
              as HabitColor,
      frequency: null == frequency
          ? _value.frequency
          : frequency // ignore: cast_nullable_to_non_nullable
              as HabitFrequency,
      habitType: null == habitType
          ? _value.habitType
          : habitType // ignore: cast_nullable_to_non_nullable
              as HabitType,
      mode: null == mode
          ? _value.mode
          : mode // ignore: cast_nullable_to_non_nullable
              as HabitMode,
      customUnit: null == customUnit
          ? _value.customUnit
          : customUnit // ignore: cast_nullable_to_non_nullable
              as String,
      amountPerTap: null == amountPerTap
          ? _value.amountPerTap
          : amountPerTap // ignore: cast_nullable_to_non_nullable
              as int,
      hasDailyGoal: null == hasDailyGoal
          ? _value.hasDailyGoal
          : hasDailyGoal // ignore: cast_nullable_to_non_nullable
              as bool,
      targetCount: null == targetCount
          ? _value.targetCount
          : targetCount // ignore: cast_nullable_to_non_nullable
              as int,
      createdAt: null == createdAt
          ? _value.createdAt
          : createdAt // ignore: cast_nullable_to_non_nullable
              as DateTime,
      updatedAt: null == updatedAt
          ? _value.updatedAt
          : updatedAt // ignore: cast_nullable_to_non_nullable
              as DateTime,
      isArchived: null == isArchived
          ? _value.isArchived
          : isArchived // ignore: cast_nullable_to_non_nullable
              as bool,
      reminderTime: freezed == reminderTime
          ? _value.reminderTime
          : reminderTime // ignore: cast_nullable_to_non_nullable
              as String?,
      isReminderEnabled: null == isReminderEnabled
          ? _value.isReminderEnabled
          : isReminderEnabled // ignore: cast_nullable_to_non_nullable
              as bool,
      alarmEnabled: null == alarmEnabled
          ? _value.alarmEnabled
          : alarmEnabled // ignore: cast_nullable_to_non_nullable
              as bool,
      alarmSoundUri: freezed == alarmSoundUri
          ? _value.alarmSoundUri
          : alarmSoundUri // ignore: cast_nullable_to_non_nullable
              as String?,
      scheduleType: null == scheduleType
          ? _value.scheduleType
          : scheduleType // ignore: cast_nullable_to_non_nullable
              as String,
      scheduleTargetCount: null == scheduleTargetCount
          ? _value.scheduleTargetCount
          : scheduleTargetCount // ignore: cast_nullable_to_non_nullable
              as int,
      scheduleIntervalDays: null == scheduleIntervalDays
          ? _value.scheduleIntervalDays
          : scheduleIntervalDays // ignore: cast_nullable_to_non_nullable
              as int,
      scheduleWeekdaysMask: null == scheduleWeekdaysMask
          ? _value.scheduleWeekdaysMask
          : scheduleWeekdaysMask // ignore: cast_nullable_to_non_nullable
              as int,
      scheduleEffectiveFromEpochDay: freezed == scheduleEffectiveFromEpochDay
          ? _value.scheduleEffectiveFromEpochDay
          : scheduleEffectiveFromEpochDay // ignore: cast_nullable_to_non_nullable
              as int?,
    ));
  }
}

/// @nodoc
@JsonSerializable()
class _$HabitImpl implements _Habit {
  const _$HabitImpl(
      {required this.id,
      required this.title,
      this.description = '',
      this.icon = 'check',
      this.color = HabitColor.blue,
      this.frequency = HabitFrequency.daily,
      this.habitType = HabitType.boolean,
      this.mode = HabitMode.normal,
      this.customUnit = '',
      this.amountPerTap = 1,
      this.hasDailyGoal = true,
      this.targetCount = 1,
      required this.createdAt,
      required this.updatedAt,
      this.isArchived = false,
      this.reminderTime,
      this.isReminderEnabled = false,
      this.alarmEnabled = false,
      this.alarmSoundUri,
      this.scheduleType = 'daily',
      this.scheduleTargetCount = 1,
      this.scheduleIntervalDays = 1,
      this.scheduleWeekdaysMask = 0,
      this.scheduleEffectiveFromEpochDay});

  factory _$HabitImpl.fromJson(Map<String, dynamic> json) =>
      _$$HabitImplFromJson(json);

  @override
  final String id;
  @override
  final String title;
  @override
  @JsonKey()
  final String description;
  @override
  @JsonKey()
  final String icon;
  @override
  @JsonKey()
  final HabitColor color;
  @override
  @JsonKey()
  final HabitFrequency frequency;
  @override
  @JsonKey()
  final HabitType habitType;
  @override
  @JsonKey()
  final HabitMode mode;
  @override
  @JsonKey()
  final String customUnit;
  @override
  @JsonKey()
  final int amountPerTap;
  @override
  @JsonKey()
  final bool hasDailyGoal;
  @override
  @JsonKey()
  final int targetCount;
  @override
  final DateTime createdAt;
  @override
  final DateTime updatedAt;
  @override
  @JsonKey()
  final bool isArchived;
  @override
  final String? reminderTime;
  @override
  @JsonKey()
  final bool isReminderEnabled;
  @override
  @JsonKey()
  final bool alarmEnabled;
  @override
  final String? alarmSoundUri;
  @override
  @JsonKey()
  final String scheduleType;
  @override
  @JsonKey()
  final int scheduleTargetCount;
  @override
  @JsonKey()
  final int scheduleIntervalDays;
  @override
  @JsonKey()
  final int scheduleWeekdaysMask;
  @override
  final int? scheduleEffectiveFromEpochDay;

  @override
  String toString() {
    return 'Habit(id: $id, title: $title, description: $description, icon: $icon, color: $color, frequency: $frequency, habitType: $habitType, mode: $mode, customUnit: $customUnit, amountPerTap: $amountPerTap, hasDailyGoal: $hasDailyGoal, targetCount: $targetCount, createdAt: $createdAt, updatedAt: $updatedAt, isArchived: $isArchived, reminderTime: $reminderTime, isReminderEnabled: $isReminderEnabled, alarmEnabled: $alarmEnabled, alarmSoundUri: $alarmSoundUri, scheduleType: $scheduleType, scheduleTargetCount: $scheduleTargetCount, scheduleIntervalDays: $scheduleIntervalDays, scheduleWeekdaysMask: $scheduleWeekdaysMask, scheduleEffectiveFromEpochDay: $scheduleEffectiveFromEpochDay)';
  }

  @override
  bool operator ==(Object other) {
    return identical(this, other) ||
        (other.runtimeType == runtimeType &&
            other is _$HabitImpl &&
            (identical(other.id, id) || other.id == id) &&
            (identical(other.title, title) || other.title == title) &&
            (identical(other.description, description) ||
                other.description == description) &&
            (identical(other.icon, icon) || other.icon == icon) &&
            (identical(other.color, color) || other.color == color) &&
            (identical(other.frequency, frequency) ||
                other.frequency == frequency) &&
            (identical(other.habitType, habitType) ||
                other.habitType == habitType) &&
            (identical(other.mode, mode) || other.mode == mode) &&
            (identical(other.customUnit, customUnit) ||
                other.customUnit == customUnit) &&
            (identical(other.amountPerTap, amountPerTap) ||
                other.amountPerTap == amountPerTap) &&
            (identical(other.hasDailyGoal, hasDailyGoal) ||
                other.hasDailyGoal == hasDailyGoal) &&
            (identical(other.targetCount, targetCount) ||
                other.targetCount == targetCount) &&
            (identical(other.createdAt, createdAt) ||
                other.createdAt == createdAt) &&
            (identical(other.updatedAt, updatedAt) ||
                other.updatedAt == updatedAt) &&
            (identical(other.isArchived, isArchived) ||
                other.isArchived == isArchived) &&
            (identical(other.reminderTime, reminderTime) ||
                other.reminderTime == reminderTime) &&
            (identical(other.isReminderEnabled, isReminderEnabled) ||
                other.isReminderEnabled == isReminderEnabled) &&
            (identical(other.alarmEnabled, alarmEnabled) ||
                other.alarmEnabled == alarmEnabled) &&
            (identical(other.alarmSoundUri, alarmSoundUri) ||
                other.alarmSoundUri == alarmSoundUri) &&
            (identical(other.scheduleType, scheduleType) ||
                other.scheduleType == scheduleType) &&
            (identical(other.scheduleTargetCount, scheduleTargetCount) ||
                other.scheduleTargetCount == scheduleTargetCount) &&
            (identical(other.scheduleIntervalDays, scheduleIntervalDays) ||
                other.scheduleIntervalDays == scheduleIntervalDays) &&
            (identical(other.scheduleWeekdaysMask, scheduleWeekdaysMask) ||
                other.scheduleWeekdaysMask == scheduleWeekdaysMask) &&
            (identical(other.scheduleEffectiveFromEpochDay,
                    scheduleEffectiveFromEpochDay) ||
                other.scheduleEffectiveFromEpochDay ==
                    scheduleEffectiveFromEpochDay));
  }

  @JsonKey(includeFromJson: false, includeToJson: false)
  @override
  int get hashCode => Object.hashAll([
        runtimeType,
        id,
        title,
        description,
        icon,
        color,
        frequency,
        habitType,
        mode,
        customUnit,
        amountPerTap,
        hasDailyGoal,
        targetCount,
        createdAt,
        updatedAt,
        isArchived,
        reminderTime,
        isReminderEnabled,
        alarmEnabled,
        alarmSoundUri,
        scheduleType,
        scheduleTargetCount,
        scheduleIntervalDays,
        scheduleWeekdaysMask,
        scheduleEffectiveFromEpochDay
      ]);

  /// Create a copy of Habit
  /// with the given fields replaced by the non-null parameter values.
  @JsonKey(includeFromJson: false, includeToJson: false)
  @override
  @pragma('vm:prefer-inline')
  _$$HabitImplCopyWith<_$HabitImpl> get copyWith =>
      __$$HabitImplCopyWithImpl<_$HabitImpl>(this, _$identity);

  @override
  Map<String, dynamic> toJson() {
    return _$$HabitImplToJson(
      this,
    );
  }
}

abstract class _Habit implements Habit {
  const factory _Habit(
      {required final String id,
      required final String title,
      final String description,
      final String icon,
      final HabitColor color,
      final HabitFrequency frequency,
      final HabitType habitType,
      final HabitMode mode,
      final String customUnit,
      final int amountPerTap,
      final bool hasDailyGoal,
      final int targetCount,
      required final DateTime createdAt,
      required final DateTime updatedAt,
      final bool isArchived,
      final String? reminderTime,
      final bool isReminderEnabled,
      final bool alarmEnabled,
      final String? alarmSoundUri,
      final String scheduleType,
      final int scheduleTargetCount,
      final int scheduleIntervalDays,
      final int scheduleWeekdaysMask,
      final int? scheduleEffectiveFromEpochDay}) = _$HabitImpl;

  factory _Habit.fromJson(Map<String, dynamic> json) = _$HabitImpl.fromJson;

  @override
  String get id;
  @override
  String get title;
  @override
  String get description;
  @override
  String get icon;
  @override
  HabitColor get color;
  @override
  HabitFrequency get frequency;
  @override
  HabitType get habitType;
  @override
  HabitMode get mode;
  @override
  String get customUnit;
  @override
  int get amountPerTap;
  @override
  bool get hasDailyGoal;
  @override
  int get targetCount;
  @override
  DateTime get createdAt;
  @override
  DateTime get updatedAt;
  @override
  bool get isArchived;
  @override
  String? get reminderTime;
  @override
  bool get isReminderEnabled;
  @override
  bool get alarmEnabled;
  @override
  String? get alarmSoundUri;
  @override
  String get scheduleType;
  @override
  int get scheduleTargetCount;
  @override
  int get scheduleIntervalDays;
  @override
  int get scheduleWeekdaysMask;
  @override
  int? get scheduleEffectiveFromEpochDay;

  /// Create a copy of Habit
  /// with the given fields replaced by the non-null parameter values.
  @override
  @JsonKey(includeFromJson: false, includeToJson: false)
  _$$HabitImplCopyWith<_$HabitImpl> get copyWith =>
      throw _privateConstructorUsedError;
}
