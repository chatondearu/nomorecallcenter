import {
  defineConfig,
  presetUno,
  transformerDirectives,
  transformerVariantGroup,
} from 'unocss'
import { nmccPreset } from './unocss/preset'

export default defineConfig({
  presets: [
    presetUno(),
    nmccPreset(),
  ],
  transformers: [transformerDirectives(), transformerVariantGroup()],
})
