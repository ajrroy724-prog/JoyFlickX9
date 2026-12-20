/**
 * JOYFLICKX Real-Time Off-Main-Thread AR Voice DSP Processor (AudioWorklet + Node Testable Core)
 *
 * Implements:
 * - Zero-allocation 512-pt / 128-hop (4x overlap) Root-Hann STFT analysis/synthesis (~8ms algorithmic latency)
 * - Peak-picked Identity Phase Locking (eliminates metallic phase-vocoder hollowness & comb artifacts)
 * - Independent Cepstral/Smoothed Log-Envelope Formant Shifting (vocal-tract size independent of F0 pitch)
 * - Latency-aligned dry/wet mix (384-sample delay match so wet/dry blending never comb-filters)
 * - Smooth exponential parameter interpolation across 128-sample quanta (click-free lens switches)
 * - Coherent low-frequency sub-harmonic blend, anti-alias Nyquist taper, DC blocker & soft limiter
 *
 * Compatible with BOTH:
 * 1) Browser / Android WebView AudioWorkletGlobalScope (`ctx.audioWorklet.addModule('/worklets/arVoiceWorklet.js')`)
 * 2) Node.js CommonJS / ESM dynamic evaluation via `globalThis.__JOYFLICKX_AR_VOICE_DSP__` / `module.exports`
 */
(function (root) {
  'use strict';

  var FFT_SIZE = 512;
  var HOP_SIZE = 128;
  var HALF_BINS = (FFT_SIZE >> 1) + 1; // 257
  var ALGO_LATENCY = FFT_SIZE - HOP_SIZE; // 384 samples
  var TWO_PI = Math.PI * 2;
  var EXPECTED_HOP_PHASE = (TWO_PI * HOP_SIZE) / FFT_SIZE; // PI / 2
  var OLA_NORM = 0.5; // Exact COLA scaling for 4x overlapping Root-Hann window: sum(sin^2) == 2.0

  function clamp(v, lo, hi) {
    if (!(v >= lo)) return lo;
    if (v > hi) return hi;
    return v;
  }

  function wrapPhase(p) {
    p = (p + Math.PI) % TWO_PI;
    if (p < 0) p += TWO_PI;
    return p - Math.PI;
  }

  // Precompute shared read-only FFT bit-reversal, twiddle, and Root-Hann window tables
  var LOG_N = 9; // 2^9 = 512
  var BIT_REV = new Int32Array(FFT_SIZE);
  var COS_TAB = new Float32Array(FFT_SIZE >> 1);
  var SIN_TAB = new Float32Array(FFT_SIZE >> 1);
  var WINDOW = new Float32Array(FFT_SIZE);
  var NYQUIST_TAPER = new Float32Array(HALF_BINS);

  for (var i = 0; i < FFT_SIZE; i++) {
    var rev = 0;
    var val = i;
    for (var b = 0; b < LOG_N; b++) {
      rev = (rev << 1) | (val & 1);
      val >>= 1;
    }
    BIT_REV[i] = rev;
    WINDOW[i] = Math.sin((Math.PI * (i + 0.5)) / FFT_SIZE);
  }
  for (var k = 0; k < (FFT_SIZE >> 1); k++) {
    var angle = (-TWO_PI * k) / FFT_SIZE;
    COS_TAB[k] = Math.cos(angle);
    SIN_TAB[k] = Math.sin(angle);
  }
  for (var kb = 0; kb < HALF_BINS; kb++) {
    var frac = kb / (HALF_BINS - 1);
    if (frac <= 0.80) {
      NYQUIST_TAPER[kb] = 1.0;
    } else {
      var u = (frac - 0.80) / 0.20;
      NYQUIST_TAPER[kb] = 0.5 * (1 + Math.cos(Math.PI * clamp(u, 0, 1)));
    }
  }

  function fftInPlace(re, im, inverse) {
    for (var i = 0; i < FFT_SIZE; i++) {
      var j = BIT_REV[i];
      if (j > i) {
        var tr = re[i];
        var ti = im[i];
        re[i] = re[j];
        im[i] = im[j];
        re[j] = tr;
        im[j] = ti;
      }
    }

    var halfSize = 1;
    while (halfSize < FFT_SIZE) {
      var step = FFT_SIZE / (halfSize << 1);
      for (var start = 0; start < FFT_SIZE; start += (halfSize << 1)) {
        var twIdx = 0;
        for (var m = 0; m < halfSize; m++) {
          var wr = COS_TAB[twIdx];
          var wi = inverse ? -SIN_TAB[twIdx] : SIN_TAB[twIdx];
          var even = start + m;
          var odd = even + halfSize;

          var or = re[odd] * wr - im[odd] * wi;
          var oi = re[odd] * wi + im[odd] * wr;

          re[odd] = re[even] - or;
          im[odd] = im[even] - oi;
          re[even] = re[even] + or;
          im[even] = im[even] + oi;

          twIdx += step;
        }
      }
      halfSize <<= 1;
    }

    if (inverse) {
      var invN = 1 / FFT_SIZE;
      for (var idx = 0; idx < FFT_SIZE; idx++) {
        re[idx] *= invN;
        im[idx] *= invN;
      }
    }
  }

  /**
   * Creates a preallocated DSP kernel state. No allocations happen inside `processHop` / `processBuffer`.
   */
  function createVoiceDspKernel(sampleRate) {
    var sr = typeof sampleRate === 'number' && Number.isFinite(sampleRate) && sampleRate >= 8000 ? sampleRate : 48000;
    return {
      sampleRate: sr,
      // Circular input analysis frame (512 samples) & synthesis overlap-add accumulator (512 samples)
      inFrame: new Float32Array(FFT_SIZE),
      inRing: new Float32Array(FFT_SIZE),
      inWrite: 0,
      olaRing: new Float32Array(FFT_SIZE),
      olaRead: 0,
      // Latency-matched dry delay line so dryWet blends never comb-filter
      dryDelay: new Float32Array(ALGO_LATENCY),
      dryIdx: 0,
      hopAccum: 0,
      // Preallocated FFT & spectral buffers
      fftRe: new Float32Array(FFT_SIZE),
      fftIm: new Float32Array(FFT_SIZE),
      mag: new Float32Array(HALF_BINS),
      phase: new Float32Array(HALF_BINS),
      prevInPhase: new Float32Array(HALF_BINS),
      instFreq: new Float32Array(HALF_BINS),
      logMag: new Float32Array(HALF_BINS),
      logEnvTmp: new Float32Array(HALF_BINS),
      logEnv: new Float32Array(HALF_BINS),
      env: new Float32Array(HALF_BINS),
      exc: new Float32Array(HALF_BINS),
      isPeak: new Uint8Array(HALF_BINS),
      nearestPeak: new Int32Array(HALF_BINS),
      prevPeakSynthPhase: new Float32Array(HALF_BINS),
      peakRotation: new Float32Array(HALF_BINS),
      outMag: new Float32Array(HALF_BINS),
      outPhase: new Float32Array(HALF_BINS),
      subPhaseAccum: new Float32Array(HALF_BINS),
      // Target + smoothed parameters
      targetPitchRatio: 1.0,
      targetFormantShift: 1.0,
      targetWarmth: 0.0,
      targetSubMix: 0.0,
      targetDoubleVoice: 0.0,
      targetModHz: 0.0,
      targetModDepth: 0.0,
      targetDryWet: 1.0,
      targetBypass: 0.0,
      curPitchRatio: 1.0,
      curFormantShift: 1.0,
      curWarmth: 0.0,
      curSubMix: 0.0,
      curDoubleVoice: 0.0,
      curModHz: 0.0,
      curModDepth: 0.0,
      curDryWet: 1.0,
      curBypass: 0.0,
      modPhase: 0.0,
      // DC blocker state
      dcPrevIn: 0.0,
      dcPrevOut: 0.0,
      // Chorus / micro-double delay line (max ~2400 samples)
      chorusRing: new Float32Array(2048),
      chorusWrite: 0,
      chorusLfoPhase: 0.0,
    };
  }

  function setKernelParams(kernel, params) {
    if (!params) return;
    if (typeof params.pitchRatio === 'number' && Number.isFinite(params.pitchRatio)) {
      kernel.targetPitchRatio = clamp(params.pitchRatio, 0.55, 1.85);
    }
    if (typeof params.formantShift === 'number' && Number.isFinite(params.formantShift)) {
      kernel.targetFormantShift = clamp(params.formantShift, 0.60, 1.60);
    }
    if (typeof params.warmth === 'number' && Number.isFinite(params.warmth)) {
      kernel.targetWarmth = clamp(params.warmth, -1.0, 1.0);
    }
    if (typeof params.subMix === 'number' && Number.isFinite(params.subMix)) {
      kernel.targetSubMix = clamp(params.subMix, 0.0, 0.45);
    }
    if (typeof params.doubleVoice === 'number' && Number.isFinite(params.doubleVoice)) {
      kernel.targetDoubleVoice = clamp(params.doubleVoice, 0.0, 0.40);
    }
    if (typeof params.modHz === 'number' && Number.isFinite(params.modHz)) {
      kernel.targetModHz = clamp(params.modHz, 0.0, 24.0);
    }
    if (typeof params.modDepth === 'number' && Number.isFinite(params.modDepth)) {
      kernel.targetModDepth = clamp(params.modDepth, 0.0, 0.35);
    }
    if (typeof params.dryWet === 'number' && Number.isFinite(params.dryWet)) {
      kernel.targetDryWet = clamp(params.dryWet, 0.0, 1.0);
    }
    if (typeof params.bypass === 'number' && Number.isFinite(params.bypass)) {
      kernel.targetBypass = clamp(params.bypass, 0.0, 1.0);
    }
    if (params.immediate) {
      kernel.curPitchRatio = kernel.targetPitchRatio;
      kernel.curFormantShift = kernel.targetFormantShift;
      kernel.curWarmth = kernel.targetWarmth;
      kernel.curSubMix = kernel.targetSubMix;
      kernel.curDoubleVoice = kernel.targetDoubleVoice;
      kernel.curModHz = kernel.targetModHz;
      kernel.curModDepth = kernel.targetModDepth;
      kernel.curDryWet = kernel.targetDryWet;
      kernel.curBypass = kernel.targetBypass;
    }
  }

  function processSpectralFrame(k) {
    var i;
    var bin;
    var re = k.fftRe;
    var im = k.fftIm;
    var mag = k.mag;
    var phase = k.phase;
    var prevIn = k.prevInPhase;
    var instFreq = k.instFreq;
    var logMag = k.logMag;
    var logEnvTmp = k.logEnvTmp;
    var logEnv = k.logEnv;
    var env = k.env;
    var exc = k.exc;
    var isPeak = k.isPeak;
    var nearestPeak = k.nearestPeak;
    var prevPeakSynth = k.prevPeakSynthPhase;
    var peakRot = k.peakRotation;
    var outMag = k.outMag;
    var outPhase = k.outPhase;

    // 1. Copy latest 512 samples chronologically from circular inRing & apply Root-Hann analysis window
    var readPos = k.inWrite;
    for (i = 0; i < FFT_SIZE; i++) {
      re[i] = k.inRing[readPos] * WINDOW[i];
      im[i] = 0.0;
      readPos = (readPos + 1) & (FFT_SIZE - 1);
    }

    // 2. Forward FFT
    fftInPlace(re, im, false);

    // 3. Polar conversion + instantaneous frequency estimation + log magnitude
    for (bin = 0; bin < HALF_BINS; bin++) {
      var rVal = re[bin];
      var iVal = im[bin];
      var m = Math.sqrt(rVal * rVal + iVal * iVal);
      var p = Math.atan2(iVal, rVal);
      mag[bin] = m;
      phase[bin] = p;
      var dPhi = wrapPhase(p - prevIn[bin] - bin * EXPECTED_HOP_PHASE);
      instFreq[bin] = bin * EXPECTED_HOP_PHASE + dPhi;
      prevIn[bin] = p;
      logMag[bin] = Math.log(m + 1e-5);
      isPeak[bin] = 0;
    }

    // 4. Two-pass symmetric triangular spectral envelope extraction (preserves crisp F1/F2 formants)
    var radius = 5;
    for (bin = 0; bin < HALF_BINS; bin++) {
      var sum1 = 0.0;
      var wSum1 = 0.0;
      var lo1 = bin - radius;
      var hi1 = bin + radius;
      for (var j = lo1; j <= hi1; j++) {
        var jj = j < 0 ? -j : j >= HALF_BINS ? HALF_BINS - 1 - (j - (HALF_BINS - 1)) : j;
        var wt1 = (radius + 1) - Math.abs(j - bin);
        sum1 += logMag[jj] * wt1;
        wSum1 += wt1;
      }
      logEnvTmp[bin] = sum1 / wSum1;
    }
    for (bin = 0; bin < HALF_BINS; bin++) {
      var sum2 = 0.0;
      var wSum2 = 0.0;
      var lo2 = bin - 3;
      var hi2 = bin + 3;
      for (var j2 = lo2; j2 <= hi2; j2++) {
        var jj2 = j2 < 0 ? -j2 : j2 >= HALF_BINS ? HALF_BINS - 1 - (j2 - (HALF_BINS - 1)) : j2;
        var wt2 = 4 - Math.abs(j2 - bin);
        sum2 += logEnvTmp[jj2] * wt2;
        wSum2 += wt2;
      }
      var le = sum2 / wSum2;
      logEnv[bin] = le;
      var eVal = Math.exp(le);
      env[bin] = eVal;
      exc[bin] = mag[bin] / (eVal > 1e-5 ? eVal : 1e-5);
    }

    // 5. Spectral peak detection & region-of-influence assignment for Identity Phase Locking
    var pitchRatio = k.curPitchRatio;
    var formantShift = k.curFormantShift;
    for (bin = 1; bin < HALF_BINS - 1; bin++) {
      if (mag[bin] >= mag[bin - 1] && mag[bin] >= mag[bin + 1] && mag[bin] > 1e-5) {
        isPeak[bin] = 1;
      }
    }
    isPeak[0] = 0;
    isPeak[HALF_BINS - 1] = 0;

    // Assign each bin strictly to its closest TRUE spectral peak (including bins below first peak!)
    var lastPeak = -1;
    for (bin = 0; bin < HALF_BINS; bin++) {
      if (isPeak[bin]) lastPeak = bin;
      nearestPeak[bin] = lastPeak;
    }
    var nextPeak = -1;
    for (bin = HALF_BINS - 1; bin >= 0; bin--) {
      if (isPeak[bin]) nextPeak = bin;
      if (nextPeak >= 0 && (nearestPeak[bin] < 0 || Math.abs(nextPeak - bin) < Math.abs(bin - nearestPeak[bin]))) {
        nearestPeak[bin] = nextPeak;
      }
      if (nearestPeak[bin] < 0) nearestPeak[bin] = 1;
    }

    // Advance phase coherently for each spectral peak and compute rigid mainlobe phase rotation
    for (bin = 1; bin < HALF_BINS - 1; bin++) {
      if (isPeak[bin]) {
        var peakOut = Math.round(bin * pitchRatio);
        if (peakOut < 1) peakOut = 1;
        if (peakOut > HALF_BINS - 2) peakOut = HALF_BINS - 2;
        var targetPhase = wrapPhase(prevPeakSynth[peakOut] + instFreq[bin] * pitchRatio);
        prevPeakSynth[peakOut] = targetPhase;
        peakRot[bin] = wrapPhase(targetPhase - phase[bin]);
      } else {
        peakRot[bin] = 0.0;
      }
    }

    // 6. Synthesize shifted fine harmonic excitation + independently scaled vocal tract formant envelope
    var warmth = k.curWarmth;
    var subMix = k.curSubMix;
    var binHz = k.sampleRate / FFT_SIZE;

    outMag[0] = mag[0] * (1.0 - subMix * 0.2);
    outPhase[0] = phase[0];

    for (bin = 1; bin < HALF_BINS; bin++) {
      var pSrc = bin / pitchRatio;
      var excVal = 0.0;
      var synPhase = 0.0;

      if (pSrc >= 0.5 && pSrc < HALF_BINS - 1.001) {
        var p0 = Math.floor(pSrc);
        var pf = pSrc - p0;
        excVal = exc[p0] * (1.0 - pf) + exc[p0 + 1] * pf;

        var srcRound = Math.round(pSrc);
        if (srcRound < 1) srcRound = 1;
        if (srcRound > HALF_BINS - 2) srcRound = HALF_BINS - 2;
        var pIn = nearestPeak[srcRound];
        var pOut = Math.round(pIn * pitchRatio);
        if (pOut < 1) pOut = 1;
        if (pOut > HALF_BINS - 2) pOut = HALF_BINS - 2;
        var lobeBin = pIn + (bin - pOut);
        if (lobeBin < 1) lobeBin = 1;
        if (lobeBin > HALF_BINS - 2) lobeBin = HALF_BINS - 2;
        synPhase = wrapPhase(phase[lobeBin] + peakRot[pIn]);
      }

      // Independent spectral envelope scaling by formantShift
      var fSrc = bin / formantShift;
      var envVal = 0.0;
      if (fSrc >= 0 && fSrc < HALF_BINS - 1.001) {
        var f0 = Math.floor(fSrc);
        var ff = fSrc - f0;
        envVal = env[f0] * (1.0 - ff) + env[f0 + 1] * ff;
      } else if (fSrc >= HALF_BINS - 1.001) {
        envVal = env[HALF_BINS - 1] * 0.5;
      }

      // Gentle musical spectral warmth/tilt shaping (smooth dB contour across speech band)
      var freqHz = bin * binHz;
      var tiltGain = 1.0;
      if (warmth !== 0.0) {
        if (freqHz < 520) {
          tiltGain *= 1.0 + warmth * 0.22 * (1.0 - freqHz / 520);
        } else if (freqHz > 2200) {
          tiltGain *= clamp(1.0 - warmth * 0.18 * Math.min(1.0, (freqHz - 2200) / 3000), 0.72, 1.28);
        }
      }

      var combinedMag = excVal * envVal * tiltGain;

      // Coherent octave-below harmonic thickness (subMix for Giant / Vampire chest depth)
      if (subMix > 0.005 && bin >= 2 && (bin << 1) < HALF_BINS - 1) {
        var octUp = bin << 1;
        var subContrib = exc[octUp] * envVal * subMix * 0.58;
        combinedMag += subContrib;
        if (excVal < 0.05) {
          synPhase = wrapPhase(phase[octUp] * 0.5);
        }
      }

      outMag[bin] = combinedMag * NYQUIST_TAPER[bin];
      outPhase[bin] = synPhase;
    }

    // Parseval RMS energy preservation so pitch-up/down & formant shifts never thin out or drop loudness
    var eIn = 0.0;
    var eOut = 0.0;
    for (bin = 1; bin < HALF_BINS - 1; bin++) {
      eIn += mag[bin] * mag[bin];
      eOut += outMag[bin] * outMag[bin];
    }
    if (eIn > 1e-7 && eOut > 1e-8) {
      var rmsComp = clamp(Math.sqrt(eIn / eOut), 0.72, 1.85);
      // Scale gently if subMix is active so sub-bass stays rich without overpowering
      if (subMix > 0.01) rmsComp = Math.min(1.65, rmsComp * (1.0 + subMix * 0.15));
      for (bin = 1; bin < HALF_BINS; bin++) {
        outMag[bin] *= rmsComp;
      }
    }

    // 7. Repack Hermitian spectrum & run Inverse FFT
    re[0] = outMag[0];
    im[0] = 0.0;
    for (bin = 1; bin < HALF_BINS - 1; bin++) {
      var mOut = outMag[bin];
      var pOut = outPhase[bin];
      var cr = mOut * Math.cos(pOut);
      var ci = mOut * Math.sin(pOut);
      re[bin] = cr;
      im[bin] = ci;
      re[FFT_SIZE - bin] = cr;
      im[FFT_SIZE - bin] = -ci;
    }
    re[HALF_BINS - 1] = outMag[HALF_BINS - 1];
    im[HALF_BINS - 1] = 0.0;

    fftInPlace(re, im, true);

    // 8. Root-Hann Synthesis Window + Overlap-Add into circular olaRing
    var wPos = k.olaRead;
    for (i = 0; i < FFT_SIZE; i++) {
      k.olaRing[wPos] += re[i] * WINDOW[i] * OLA_NORM;
      wPos = (wPos + 1) & (FFT_SIZE - 1);
    }
  }

  /**
   * Processes an arbitrary mono sample block (typically 128 samples in AudioWorklet or larger in unit tests).
   */
  function processVoiceBuffer(k, input, output) {
    var len = input.length;
    var smoothAlpha = 0.14; // Smooth per-hop transition (~20ms)

    for (var i = 0; i < len; i++) {
      var rawIn = input[i];
      if (!Number.isFinite(rawIn)) rawIn = 0.0;

      // Latency-matched dry delay line
      var dryDelayed = k.dryDelay[k.dryIdx];
      k.dryDelay[k.dryIdx] = rawIn;
      k.dryIdx = (k.dryIdx + 1) % ALGO_LATENCY;

      // Write into analysis ring
      k.inRing[k.inWrite] = rawIn;
      k.inWrite = (k.inWrite + 1) & (FFT_SIZE - 1);

      // Read already overlap-added sample & zero slot for future OLA frames
      var wetSample = k.olaRing[k.olaRead];
      k.olaRing[k.olaRead] = 0.0;
      k.olaRead = (k.olaRead + 1) & (FFT_SIZE - 1);

      // Trigger STFT frame every HOP_SIZE (128) samples
      k.hopAccum += 1;
      if (k.hopAccum >= HOP_SIZE) {
        k.hopAccum = 0;
        k.curPitchRatio += (k.targetPitchRatio - k.curPitchRatio) * smoothAlpha;
        k.curFormantShift += (k.targetFormantShift - k.curFormantShift) * smoothAlpha;
        k.curWarmth += (k.targetWarmth - k.curWarmth) * smoothAlpha;
        k.curSubMix += (k.targetSubMix - k.curSubMix) * smoothAlpha;
        k.curDoubleVoice += (k.targetDoubleVoice - k.curDoubleVoice) * smoothAlpha;
        k.curModHz += (k.targetModHz - k.curModHz) * smoothAlpha;
        k.curModDepth += (k.targetModDepth - k.curModDepth) * smoothAlpha;
        k.curDryWet += (k.targetDryWet - k.curDryWet) * smoothAlpha;
        k.curBypass += (k.targetBypass - k.curBypass) * 0.28;

        // Always keep in-phase tracking synchronized even when bypassed so un-bypassing never glitches
        processSpectralFrame(k);
      }

      // Optional smooth voice doubling micro-chorus (rich character without metallic comb ringing)
      if (k.curDoubleVoice > 0.004) {
        k.chorusRing[k.chorusWrite] = wetSample;
        k.chorusLfoPhase += (TWO_PI * 2.1) / k.sampleRate;
        if (k.chorusLfoPhase > TWO_PI) k.chorusLfoPhase -= TWO_PI;
        var delaySamples = 180 + Math.sin(k.chorusLfoPhase) * 65; // ~3.7ms +/- 1.3ms
        var rIdx = (k.chorusWrite - delaySamples + 2048) % 2048;
        var i0 = Math.floor(rIdx);
        var i1 = (i0 + 1) & 2047;
        var frac = rIdx - i0;
        var chorused = k.chorusRing[i0] * (1.0 - frac) + k.chorusRing[i1] * frac;
        wetSample = wetSample * (1.0 - k.curDoubleVoice * 0.35) + chorused * k.curDoubleVoice;
        k.chorusWrite = (k.chorusWrite + 1) & 2047;
      }

      // Optional unipolar vocal shimmer modulation (strictly >= 0.65, zero bipolar zero-crossing buzz!)
      if (k.curModDepth > 0.003 && k.curModHz > 0.1) {
        k.modPhase += (TWO_PI * k.curModHz) / k.sampleRate;
        if (k.modPhase > TWO_PI) k.modPhase -= TWO_PI;
        var envMod = 1.0 - 0.5 * k.curModDepth * (1.0 - Math.cos(k.modPhase));
        wetSample *= envMod;
      }

      // Latency-aligned wet/dry blend & smooth bypass crossfade
      var dryWet = k.curDryWet;
      var activeMix = dryDelayed * (1.0 - dryWet) + wetSample * dryWet;
      var bypassedMix = activeMix * (1.0 - k.curBypass) + dryDelayed * k.curBypass;

      // Clean DC blocker (fc ~ 38 Hz @ 48kHz)
      var dcOut = bypassedMix - k.dcPrevIn + 0.995 * k.dcPrevOut;
      k.dcPrevIn = bypassedMix;
      k.dcPrevOut = dcOut;

      // Transparent below 0.78, smooth soft-knee ceiling above 0.78 capped at 0.96
      var safeOut = 0.0;
      if (Number.isFinite(dcOut)) {
        var absOut = Math.abs(dcOut);
        if (absOut <= 0.78) {
          safeOut = dcOut;
        } else {
          var signOut = dcOut >= 0 ? 1.0 : -1.0;
          safeOut = signOut * (0.78 + 0.18 * Math.tanh((absOut - 0.78) / 0.18));
        }
      }
      output[i] = clamp(safeOut, -0.96, 0.96);
    }
  }

  var exportedDsp = {
    FFT_SIZE: FFT_SIZE,
    HOP_SIZE: HOP_SIZE,
    ALGO_LATENCY: ALGO_LATENCY,
    createVoiceDspKernel: createVoiceDspKernel,
    setKernelParams: setKernelParams,
    processVoiceBuffer: processVoiceBuffer,
  };

  root.__JOYFLICKX_AR_VOICE_DSP__ = exportedDsp;
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = exportedDsp;
  }

  // Register AudioWorkletProcessor when executing inside browser AudioWorkletGlobalScope
  if (typeof AudioWorkletProcessor !== 'undefined' && typeof registerProcessor === 'function') {
    class JoyflickxArVoiceProcessor extends AudioWorkletProcessor {
      static get parameterDescriptors() {
        return [
          { name: 'pitchRatio', defaultValue: 1.0, minValue: 0.55, maxValue: 1.85, automationRate: 'k-rate' },
          { name: 'formantShift', defaultValue: 1.0, minValue: 0.60, maxValue: 1.60, automationRate: 'k-rate' },
          { name: 'warmth', defaultValue: 0.0, minValue: -1.0, maxValue: 1.0, automationRate: 'k-rate' },
          { name: 'subMix', defaultValue: 0.0, minValue: 0.0, maxValue: 0.45, automationRate: 'k-rate' },
          { name: 'doubleVoice', defaultValue: 0.0, minValue: 0.0, maxValue: 0.40, automationRate: 'k-rate' },
          { name: 'modHz', defaultValue: 0.0, minValue: 0.0, maxValue: 24.0, automationRate: 'k-rate' },
          { name: 'modDepth', defaultValue: 0.0, minValue: 0.0, maxValue: 0.35, automationRate: 'k-rate' },
          { name: 'dryWet', defaultValue: 1.0, minValue: 0.0, maxValue: 1.0, automationRate: 'k-rate' },
          { name: 'bypass', defaultValue: 0.0, minValue: 0.0, maxValue: 1.0, automationRate: 'k-rate' },
        ];
      }

      constructor(options) {
        super();
        var sr = typeof sampleRate === 'number' && sampleRate > 0 ? sampleRate : 48000;
        this.kernel = createVoiceDspKernel(sr);
        this.disposed = false;
        var initOpts = options && options.processorOptions ? options.processorOptions : null;
        if (initOpts) {
          setKernelParams(this.kernel, Object.assign({}, initOpts, { immediate: true }));
        }
        this.port.onmessage = (event) => {
          var msg = event && event.data;
          if (!msg) return;
          if (msg.type === 'dispose') {
            this.disposed = true;
            return;
          }
          if (msg.type === 'params' && msg.params) {
            setKernelParams(this.kernel, msg.params);
          }
        };
      }

      process(inputs, outputs, parameters) {
        if (this.disposed) return false;
        var outputGroup = outputs[0];
        if (!outputGroup || outputGroup.length === 0) return true;
        var outCh0 = outputGroup[0];
        var inputGroup = inputs[0];
        var inCh0 = inputGroup && inputGroup.length > 0 ? inputGroup[0] : null;

        // Apply k-rate AudioParam values if connected/scheduled
        if (parameters) {
          if (parameters.pitchRatio && parameters.pitchRatio.length > 0) {
            this.kernel.targetPitchRatio = clamp(parameters.pitchRatio[0], 0.55, 1.85);
          }
          if (parameters.formantShift && parameters.formantShift.length > 0) {
            this.kernel.targetFormantShift = clamp(parameters.formantShift[0], 0.60, 1.60);
          }
          if (parameters.warmth && parameters.warmth.length > 0) {
            this.kernel.targetWarmth = clamp(parameters.warmth[0], -1.0, 1.0);
          }
          if (parameters.subMix && parameters.subMix.length > 0) {
            this.kernel.targetSubMix = clamp(parameters.subMix[0], 0.0, 0.45);
          }
          if (parameters.doubleVoice && parameters.doubleVoice.length > 0) {
            this.kernel.targetDoubleVoice = clamp(parameters.doubleVoice[0], 0.0, 0.40);
          }
          if (parameters.modHz && parameters.modHz.length > 0) {
            this.kernel.targetModHz = clamp(parameters.modHz[0], 0.0, 24.0);
          }
          if (parameters.modDepth && parameters.modDepth.length > 0) {
            this.kernel.targetModDepth = clamp(parameters.modDepth[0], 0.0, 0.35);
          }
          if (parameters.dryWet && parameters.dryWet.length > 0) {
            this.kernel.targetDryWet = clamp(parameters.dryWet[0], 0.0, 1.0);
          }
          if (parameters.bypass && parameters.bypass.length > 0) {
            this.kernel.targetBypass = clamp(parameters.bypass[0], 0.0, 1.0);
          }
        }

        if (!inCh0 || inCh0.length === 0) {
          if (!this._zeroIn || this._zeroIn.length !== outCh0.length) {
            this._zeroIn = new Float32Array(outCh0.length);
          }
          processVoiceBuffer(this.kernel, this._zeroIn, outCh0);
        } else {
          processVoiceBuffer(this.kernel, inCh0, outCh0);
        }

        for (var ch = 1; ch < outputGroup.length; ch++) {
          outputGroup[ch].set(outCh0);
        }
        return true;
      }
    }

    registerProcessor('ar-voice-processor', JoyflickxArVoiceProcessor);
  }
})(typeof globalThis !== 'undefined' ? globalThis : self);
