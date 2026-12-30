using System;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Media.Animation;

namespace ElectricalPOS.Utilities
{
    /// <summary>
    /// Smooth, hardware-accelerated WPF motion primitives tuned for 60fps on Windows 10.
    /// </summary>
    public static class MotionHelper
    {
        private static readonly CubicEase EaseOut = FreezeEase(new CubicEase { EasingMode = EasingMode.EaseOut });
        private static readonly CubicEase EaseInOut = FreezeEase(new CubicEase { EasingMode = EasingMode.EaseInOut });
        private static readonly QuinticEase QuintEaseOut = FreezeEase(new QuinticEase { EasingMode = EasingMode.EaseOut });

        private static T FreezeEase<T>(T ease) where T : EasingFunctionBase
        {
            if (ease.CanFreeze) ease.Freeze();
            return ease;
        }

        /// <summary>
        /// Honors Windows "Show animations in Windows" accessibility setting.
        /// </summary>
        public static bool AnimationsEnabled => SystemParameters.ClientAreaAnimation;

        /// <summary>
        /// Ensures an element has a mutable TranslateTransform inside a TransformGroup or directly.
        /// </summary>
        private static TranslateTransform EnsureTranslateTransform(FrameworkElement element)
        {
            if (element.RenderTransform.IsFrozen)
                element.RenderTransform = element.RenderTransform.CloneCurrentValue();

            if (element.RenderTransform is TranslateTransform existing)
            {
                if (existing.IsFrozen)
                {
                    existing = existing.CloneCurrentValue();
                    element.RenderTransform = existing;
                }
                return existing;
            }

            if (element.RenderTransform is TransformGroup group)
            {
                for (int i = 0; i < group.Children.Count; i++)
                {
                    if (group.Children[i] is TranslateTransform tt)
                    {
                        if (tt.IsFrozen)
                        {
                            tt = tt.CloneCurrentValue();
                            group.Children[i] = tt;
                        }
                        return tt;
                    }
                }
                var added = new TranslateTransform();
                group.Children.Add(added);
                return added;
            }

            var translate = new TranslateTransform();
            element.RenderTransform = translate;
            return translate;
        }

        /// <summary>
        /// Elegant fade + subtle vertical rise used when switching pages inside MainWindow.
        /// </summary>
        public static void AnimatePageTransition(FrameworkElement element, double offsetY = 18, int durationMs = 240)
        {
            if (element == null) return;

            var translate = EnsureTranslateTransform(element);
            if (!AnimationsEnabled)
            {
                element.BeginAnimation(UIElement.OpacityProperty, null);
                translate.BeginAnimation(TranslateTransform.YProperty, null);
                element.Opacity = 1;
                translate.Y = 0;
                return;
            }

            element.Opacity = 0;
            translate.Y = offsetY;

            var fade = new DoubleAnimation(0, 1, TimeSpan.FromMilliseconds(durationMs))
            {
                EasingFunction = EaseOut
            };
            var slide = new DoubleAnimation(offsetY, 0, TimeSpan.FromMilliseconds(durationMs + 30))
            {
                EasingFunction = QuintEaseOut
            };

            element.BeginAnimation(UIElement.OpacityProperty, fade);
            translate.BeginAnimation(TranslateTransform.YProperty, slide);
        }

        /// <summary>
        /// Staggered entrance animation for cards or list containers.
        /// </summary>
        public static void AnimateStaggeredChildren(Panel panel, int stepDelayMs = 40, int durationMs = 240)
        {
            if (panel == null) return;

            if (!AnimationsEnabled)
            {
                foreach (UIElement child in panel.Children)
                {
                    if (child is FrameworkElement fe && fe.Visibility == Visibility.Visible)
                        fe.Opacity = 1;
                }
                return;
            }

            int index = 0;
            foreach (UIElement child in panel.Children)
            {
                if (child is not FrameworkElement fe || fe.Visibility != Visibility.Visible)
                    continue;

                var translate = EnsureTranslateTransform(fe);
                var delay = TimeSpan.FromMilliseconds(index * stepDelayMs);
                fe.Opacity = 0;
                translate.Y = 14;

                var fade = new DoubleAnimation(0, 1, TimeSpan.FromMilliseconds(durationMs))
                {
                    BeginTime = delay,
                    EasingFunction = EaseOut
                };
                var slide = new DoubleAnimation(14, 0, TimeSpan.FromMilliseconds(durationMs + 30))
                {
                    BeginTime = delay,
                    EasingFunction = QuintEaseOut
                };

                fe.BeginAnimation(UIElement.OpacityProperty, fade);
                translate.BeginAnimation(TranslateTransform.YProperty, slide);
                index++;
            }
        }

        /// <summary>
        /// Subtle horizontal shake for validation errors (e.g. invalid login credentials).
        /// </summary>
        public static void AnimateShake(FrameworkElement element)
        {
            if (element == null || !AnimationsEnabled) return;

            var translate = EnsureTranslateTransform(element);
            var keyframes = new DoubleAnimationUsingKeyFrames
            {
                Duration = TimeSpan.FromMilliseconds(320)
            };
            keyframes.KeyFrames.Add(new EasingDoubleKeyFrame(0, KeyTime.FromPercent(0)));
            keyframes.KeyFrames.Add(new EasingDoubleKeyFrame(-8, KeyTime.FromPercent(0.15)));
            keyframes.KeyFrames.Add(new EasingDoubleKeyFrame(7, KeyTime.FromPercent(0.32)));
            keyframes.KeyFrames.Add(new EasingDoubleKeyFrame(-5, KeyTime.FromPercent(0.50)));
            keyframes.KeyFrames.Add(new EasingDoubleKeyFrame(3, KeyTime.FromPercent(0.68)));
            keyframes.KeyFrames.Add(new EasingDoubleKeyFrame(-2, KeyTime.FromPercent(0.84)));
            keyframes.KeyFrames.Add(new EasingDoubleKeyFrame(0, KeyTime.FromPercent(1.0)));

            translate.BeginAnimation(TranslateTransform.XProperty, keyframes);
        }

        /// <summary>
        /// Smooth entrance for modal dialogs / command palette.
        /// </summary>
        public static void AnimateModalOpen(FrameworkElement element)
        {
            if (element == null) return;

            if (!AnimationsEnabled)
            {
                element.Opacity = 1;
                return;
            }

            element.RenderTransformOrigin = new Point(0.5, 0.5);
            var scale = new ScaleTransform(0.96, 0.96);
            var translate = new TranslateTransform(0, -8);
            var group = new TransformGroup();
            group.Children.Add(scale);
            group.Children.Add(translate);
            element.RenderTransform = group;
            element.Opacity = 0;

            var duration = TimeSpan.FromMilliseconds(190);
            element.BeginAnimation(UIElement.OpacityProperty, new DoubleAnimation(0, 1, duration) { EasingFunction = EaseOut });
            scale.BeginAnimation(ScaleTransform.ScaleXProperty, new DoubleAnimation(0.96, 1, duration) { EasingFunction = QuintEaseOut });
            scale.BeginAnimation(ScaleTransform.ScaleYProperty, new DoubleAnimation(0.96, 1, duration) { EasingFunction = QuintEaseOut });
            translate.BeginAnimation(TranslateTransform.YProperty, new DoubleAnimation(-8, 0, duration) { EasingFunction = QuintEaseOut });
        }

        /// <summary>
        /// Retained for API compatibility. Continuous background animations are intentionally
        /// disabled to keep idle CPU/GPU consumption minimal on Intel UHD 620 / low-power hardware.
        /// </summary>
        public static void StartAmbientFloat(FrameworkElement element, double deltaX, double deltaY, double durationSeconds)
        {
            // No-op by design: static radial gradient orbs look crisp with 0% idle GPU overhead.
        }

        /// <summary>
        /// Smoothly animates a Grid ColumnDefinition width (used for collapsible sidebar).
        /// </summary>
        public static void AnimateColumnWidth(ColumnDefinition column, double toWidth, int durationMs = 200)
        {
            if (column == null) return;

            if (!AnimationsEnabled)
            {
                column.BeginAnimation(ColumnDefinition.WidthProperty, null);
                column.Width = new GridLength(toWidth, GridUnitType.Pixel);
                return;
            }

            var fromWidth = column.ActualWidth > 0 ? column.ActualWidth : column.Width.Value;
            var animation = new GridLengthAnimation
            {
                From = new GridLength(fromWidth, GridUnitType.Pixel),
                To = new GridLength(toWidth, GridUnitType.Pixel),
                Duration = TimeSpan.FromMilliseconds(durationMs),
                EasingFunction = QuintEaseOut
            };

            column.BeginAnimation(ColumnDefinition.WidthProperty, animation);
        }
    }

    /// <summary>
    /// Custom AnimationTimeline for smooth GridLength transitions (WPF lacks one built-in).
    /// </summary>
    public class GridLengthAnimation : AnimationTimeline
    {
        public static readonly DependencyProperty FromProperty =
            DependencyProperty.Register(nameof(From), typeof(GridLength), typeof(GridLengthAnimation));

        public static readonly DependencyProperty ToProperty =
            DependencyProperty.Register(nameof(To), typeof(GridLength), typeof(GridLengthAnimation));

        public static readonly DependencyProperty EasingFunctionProperty =
            DependencyProperty.Register(nameof(EasingFunction), typeof(IEasingFunction), typeof(GridLengthAnimation));

        public GridLength From
        {
            get => (GridLength)GetValue(FromProperty);
            set => SetValue(FromProperty, value);
        }

        public GridLength To
        {
            get => (GridLength)GetValue(ToProperty);
            set => SetValue(ToProperty, value);
        }

        public IEasingFunction? EasingFunction
        {
            get => (IEasingFunction?)GetValue(EasingFunctionProperty);
            set => SetValue(EasingFunctionProperty, value);
        }

        public override Type TargetPropertyType => typeof(GridLength);

        protected override Freezable CreateInstanceCore() => new GridLengthAnimation();

        public override object GetCurrentValue(object defaultOriginValue, object defaultDestinationValue, AnimationClock animationClock)
        {
            double progress = animationClock.CurrentProgress ?? 0;
            if (EasingFunction != null)
            {
                progress = EasingFunction.Ease(progress);
            }

            double fromVal = From.Value;
            double toVal = To.Value;
            double current = fromVal + (toVal - fromVal) * progress;
            return new GridLength(Math.Max(0, current), GridUnitType.Pixel);
        }
    }
}
