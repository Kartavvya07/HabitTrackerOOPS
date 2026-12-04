import '../bridge/backend_channel.dart';
import 'notification_service.dart';

/// Thin [NotificationService] backed by the native Java AlarmManager/NotificationCompat layer.
class ChannelNotificationService implements NotificationService {
  final BackendChannel _channel;

  ChannelNotificationService([BackendChannel? channel])
      : _channel = channel ?? BackendChannel.instance;

  @override
  Future<void> initialize() async {
    // Notification channel and boot/startup reconciliation are handled in MainActivity.java.
  }

  @override
  Future<bool> requestPermissions() async {
    final granted =
        await _channel.invoke<bool>('requestNotificationPermissions');
    return granted ?? false;
  }

  @override
  Future<bool> hasPermissions() async {
    final granted = await _channel.invoke<bool>('hasNotificationPermissions');
    return granted ?? false;
  }

  @override
  Future<void> showNotificationNow({
    required int id,
    required String title,
    required String body,
    String? payload,
  }) async {
    await _channel.invoke<void>('showNotificationNow', {
      'id': id,
      'title': title,
      'body': body,
      if (payload != null) 'payload': payload,
    });
  }

  @override
  Future<void> scheduleNotification({
    required int id,
    required String title,
    required String body,
    required DateTime scheduledDate,
    String? payload,
  }) async {
    await _channel.invoke<void>('scheduleNotification', {
      'id': id,
      'title': title,
      'body': body,
      'scheduledDateMillis': scheduledDate.millisecondsSinceEpoch,
      if (payload != null) 'payload': payload,
    });
  }

  @override
  Future<void> cancelNotification(int id) async {
    await _channel.invoke<void>('cancelNotification', {'id': id});
  }

  @override
  Future<void> cancelAllNotifications() async {
    await _channel.invoke<void>('cancelAllNotifications');
  }

  @override
  Future<List<dynamic>> getPendingNotifications() async {
    return const [];
  }
}
