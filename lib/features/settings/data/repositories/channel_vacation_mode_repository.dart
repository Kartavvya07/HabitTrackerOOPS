import '../../../../core/bridge/backend_channel.dart';
import '../../domain/repositories/vacation_mode_repository.dart';

/// Thin [VacationModeRepository] backed by native Java SettingsRepository via [BackendChannel].
class ChannelVacationModeRepository implements VacationModeRepository {
  final BackendChannel _channel;

  ChannelVacationModeRepository([BackendChannel? channel])
      : _channel = channel ?? BackendChannel.instance;

  @override
  Future<bool> isVacationModeEnabled() async {
    final result = await _channel.invoke<bool>('isVacationModeEnabled');
    return result ?? false;
  }

  @override
  Future<void> setVacationMode(bool enabled) async {
    await _channel.invoke<void>('setVacationMode', {'enabled': enabled});
  }

  @override
  Stream<bool> watchVacationMode() async* {
    yield await isVacationModeEnabled();
    await for (final table in _channel.tableChanges) {
      if (table == 'settings') {
        yield await isVacationModeEnabled();
      }
    }
  }
}
