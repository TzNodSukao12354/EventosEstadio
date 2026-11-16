import { bootstrapApplication } from '@angular/platform-browser';
import { WebPublicaApp } from '../app/web-publica/web-publica';
import { webPublicaConfig } from '../app/web-publica/web-publica.config';

bootstrapApplication(WebPublicaApp, webPublicaConfig)
  .catch((err) => console.error(err));
