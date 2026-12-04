export interface Registration {
  readonly id: string;
  readonly active: boolean;
  close(): void;
}

export const registration = {
  create(id: string, close: () => void): Registration {
    let active = true;
    return {
      id,
      get active(): boolean {
        return active;
      },
      close(): void {
        if (active) {
          active = false;
          close();
        }
      },
    };
  },
} as const;
