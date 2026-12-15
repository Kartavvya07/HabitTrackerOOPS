import 'package:flutter/material.dart';
import '../../domain/entities/habit_color.dart';
import '../extensions/habit_color_extension.dart';

class ColorSelector extends StatelessWidget {
  final HabitColor selectedColor;
  final ValueChanged<HabitColor> onColorSelected;

  const ColorSelector({
    super.key,
    required this.selectedColor,
    required this.onColorSelected,
  });

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          'Color',
          style: Theme.of(context).textTheme.titleSmall?.copyWith(
                fontWeight: FontWeight.bold,
              ),
        ),
        const SizedBox(height: 8),
        Wrap(
          spacing: 12,
          runSpacing: 12,
          children: HabitColor.values.map((color) {
            final isSelected = color == selectedColor;
            final colors = Theme.of(context).colorScheme;
            final tint = Color.alphaBlend(
                color.color.withValues(alpha: 0.34), colors.surface);
            return Semantics(
              label: '${color.displayName} color option',
              selected: isSelected,
              button: true,
              child: InkWell(
                onTap: () => onColorSelected(color),
                borderRadius: BorderRadius.circular(24),
                child: AnimatedContainer(
                  duration: const Duration(milliseconds: 200),
                  width: 48,
                  height: 48,
                  decoration: BoxDecoration(
                    color: tint,
                    shape: BoxShape.circle,
                    border: isSelected
                        ? Border.all(
                            color: colors.onSurface,
                            width: 2,
                          )
                        : null,
                  ),
                  child: isSelected
                      ? Icon(
                          Icons.check,
                          color: colors.onSurface,
                          size: 22,
                        )
                      : null,
                ),
              ),
            );
          }).toList(),
        ),
      ],
    );
  }
}
