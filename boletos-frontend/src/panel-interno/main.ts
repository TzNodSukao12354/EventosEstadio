import { bootstrapApplication } from '@angular/platform-browser';
import { PanelInternoApp } from '../app/panel-interno/panel-interno';
import { panelInternoConfig } from '../app/panel-interno/panel-interno.config';

bootstrapApplication(PanelInternoApp, panelInternoConfig)
  .catch((err) => console.error(err));
