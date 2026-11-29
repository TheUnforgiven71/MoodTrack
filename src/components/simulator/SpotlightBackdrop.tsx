import React, { useId } from 'react';

export interface SpotlightCutoutRect {
  left: number;
  top: number;
  width: number;
  height: number;
  borderRadius?: number;
}

interface SpotlightBackdropProps {
  cutout: SpotlightCutoutRect | null;
  scrimColor?: string;
  onTargetClick?: () => void;
  targetAriaLabel?: string;
  onBackdropClick?: () => void;
}

/**
 * Semi-transparent darkened backdrop overlay with an SVG mask cutout that
 * leaves the highlighted target sharp and legible while dimming the rest of the screen.
 */
export const SpotlightBackdrop: React.FC<SpotlightBackdropProps> = ({
  cutout,
  scrimColor = 'rgba(15, 23, 42, 0.78)',
  onTargetClick,
  targetAriaLabel,
  onBackdropClick,
}) => {
  const maskId = useId();
  const radius = cutout?.borderRadius ?? 16;

  return (
    <div className="fixed inset-0 pointer-events-auto">
      {/* Full-viewport semi-transparent darkened scrim with vector mask hole */}
      <svg
        aria-hidden="true"
        className="fixed inset-0 w-full h-full pointer-events-none transition-opacity duration-200"
      >
        <defs>
          <mask id={maskId}>
            <rect width="100%" height="100%" fill="white" />
            {cutout && (
              <rect
                x={cutout.left}
                y={cutout.top}
                width={cutout.width}
                height={cutout.height}
                rx={radius}
                ry={radius}
                fill="black"
                className="transition-all duration-200"
              />
            )}
          </mask>
        </defs>
        <rect
          width="100%"
          height="100%"
          fill={scrimColor}
          mask={`url(#${maskId})`}
        />
      </svg>

      {/* Background interaction shield so stray taps do not hit dimmed controls */}
      <div
        aria-hidden="true"
        onClick={onBackdropClick}
        className="fixed inset-0"
      />

      {/* Illuminated focus ring (and optional target tap hitbox) */}
      {cutout &&
        (onTargetClick ? (
          <button
            type="button"
            onClick={onTargetClick}
            aria-label={targetAriaLabel}
            style={{
              left: cutout.left,
              top: cutout.top,
              width: cutout.width,
              height: cutout.height,
              borderRadius: radius,
            }}
            className="fixed border-2 border-[#6750A4] dark:border-[#A855F7] shadow-[0_0_0_4px_rgba(103,80,164,0.22)] dark:shadow-[0_0_0_4px_rgba(168,85,247,0.28)] cursor-pointer transition-all duration-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white"
          />
        ) : (
          <div
            aria-hidden="true"
            style={{
              left: cutout.left,
              top: cutout.top,
              width: cutout.width,
              height: cutout.height,
              borderRadius: radius,
            }}
            className="fixed border-2 border-[#6750A4] dark:border-[#A855F7] shadow-[0_0_0_4px_rgba(103,80,164,0.22)] dark:shadow-[0_0_0_4px_rgba(168,85,247,0.28)] pointer-events-none transition-all duration-200"
          />
        ))}
    </div>
  );
};
