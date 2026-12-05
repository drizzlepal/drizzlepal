/**
 * 海底世界水下环境音效（Web Audio 程序化合成，无外部音频资源）。
 * 组成：低频轰鸣 + 低通滤波的“闷响”水声 + 缓慢起伏 + 随机气泡声。
 */
export class UnderwaterAudio {
  private ctx: AudioContext | null = null;
  private master: GainNode | null = null;
  private bubbleTimer: number | null = null;
  private started = false;

  get isStarted(): boolean {
    return this.started;
  }

  /** 启动音频（需用户手势后才能出声）。可重复调用，内部幂等。 */
  async start(): Promise<void> {
    if (this.started) return;
    const Ctor = window.AudioContext;
    if (!Ctor) return;

    const ctx = new Ctor();
    this.ctx = ctx;
    try {
      await ctx.resume();
    } catch {
      // 忽略：等待下一次手势重试
    }

    const master = ctx.createGain();
    master.gain.value = 0.0001;
    master.connect(ctx.destination);
    this.master = master;

    // 闷响水声：棕噪声 -> 两级低通
    const noise = ctx.createBufferSource();
    noise.buffer = this.makeNoiseBuffer(ctx, 4);
    noise.loop = true;

    const lp1 = ctx.createBiquadFilter();
    lp1.type = "lowpass";
    lp1.frequency.value = 420;
    lp1.Q.value = 0.7;

    const lp2 = ctx.createBiquadFilter();
    lp2.type = "lowpass";
    lp2.frequency.value = 900;

    const noiseGain = ctx.createGain();
    noiseGain.gain.value = 0.55;

    noise.connect(lp1);
    lp1.connect(lp2);
    lp2.connect(noiseGain);
    noiseGain.connect(master);
    noise.start();

    // 缓慢起伏：LFO 调制低通截止频率
    const lfo = ctx.createOscillator();
    lfo.frequency.value = 0.07;
    const lfoGain = ctx.createGain();
    lfoGain.gain.value = 200;
    lfo.connect(lfoGain);
    lfoGain.connect(lp1.frequency);
    lfo.start();

    // 低频轰鸣
    const drone = ctx.createOscillator();
    drone.type = "sine";
    drone.frequency.value = 52;
    const droneGain = ctx.createGain();
    droneGain.gain.value = 0.09;
    drone.connect(droneGain);
    droneGain.connect(master);
    drone.start();

    // 淡入
    const now = ctx.currentTime;
    master.gain.cancelScheduledValues(now);
    master.gain.setValueAtTime(0.0001, now);
    master.gain.exponentialRampToValueAtTime(0.6, now + 2.5);

    this.started = true;
    this.scheduleBubble();
  }

  /** 停止并淡出，释放音频上下文。 */
  stop(): void {
    if (this.bubbleTimer !== null) {
      window.clearTimeout(this.bubbleTimer);
      this.bubbleTimer = null;
    }
    const ctx = this.ctx;
    const master = this.master;
    if (ctx && master) {
      const t = ctx.currentTime;
      master.gain.cancelScheduledValues(t);
      master.gain.setValueAtTime(Math.max(master.gain.value, 0.0001), t);
      master.gain.exponentialRampToValueAtTime(0.0001, t + 0.4);
      window.setTimeout(() => {
        void ctx.close().catch(() => {});
      }, 500);
    }
    this.ctx = null;
    this.master = null;
    this.started = false;
  }

  private scheduleBubble(): void {
    this.bubbleTimer = window.setTimeout(() => {
      this.bubble();
      this.scheduleBubble();
    }, 350 + Math.random() * 1900);
  }

  /** 一颗气泡上浮的“咕嘟”声。 */
  private bubble(): void {
    const ctx = this.ctx;
    const master = this.master;
    if (!ctx || !master || ctx.state !== "running") return;
    const t = ctx.currentTime;
    const osc = ctx.createOscillator();
    osc.type = "sine";
    const f0 = 280 + Math.random() * 520;
    osc.frequency.setValueAtTime(f0, t);
    osc.frequency.exponentialRampToValueAtTime(f0 * 2.4, t + 0.12);

    const g = ctx.createGain();
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(0.1, t + 0.012);
    g.gain.exponentialRampToValueAtTime(0.0001, t + 0.19);

    osc.connect(g);
    g.connect(master);
    osc.start(t);
    osc.stop(t + 0.22);
  }

  /** 生成棕噪声缓冲（更像水下闷响）。 */
  private makeNoiseBuffer(ctx: AudioContext, seconds: number): AudioBuffer {
    const len = Math.floor(ctx.sampleRate * seconds);
    const buffer = ctx.createBuffer(1, len, ctx.sampleRate);
    const data = buffer.getChannelData(0);
    let last = 0;
    for (let i = 0; i < len; i++) {
      const white = Math.random() * 2 - 1;
      last = (last + 0.02 * white) / 1.02;
      data[i] = last * 3.2;
    }
    return buffer;
  }
}