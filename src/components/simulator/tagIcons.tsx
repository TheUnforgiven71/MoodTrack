import React from 'react';
import {
  Home,
  Briefcase,
  Trees,
  Bus,
  Coffee,
  User,
  Users,
  Heart,
  Building2,
  Laptop,
  Utensils,
  Bed,
  Dumbbell,
  Gamepad2,
  Sparkles,
  ListChecks,
  Footprints,
  MoreHorizontal,
  Star,
  Tag,
} from 'lucide-react';

export function renderTagIcon(iconKey?: string, className = 'w-3.5 h-3.5'): React.ReactNode {
  switch (iconKey) {
    case 'fa-house':
      return <Home className={className} />;
    case 'fa-briefcase':
      return <Briefcase className={className} />;
    case 'fa-tree':
      return <Trees className={className} />;
    case 'fa-bus':
      return <Bus className={className} />;
    case 'fa-mug-hot':
      return <Coffee className={className} />;
    case 'fa-user':
      return <User className={className} />;
    case 'fa-people-roof':
    case 'fa-user-group':
      return <Users className={className} />;
    case 'fa-heart':
      return <Heart className={className} />;
    case 'fa-building-user':
      return <Building2 className={className} />;
    case 'fa-laptop':
      return <Laptop className={className} />;
    case 'fa-utensils':
      return <Utensils className={className} />;
    case 'fa-bed':
      return <Bed className={className} />;
    case 'fa-dumbbell':
      return <Dumbbell className={className} />;
    case 'fa-gamepad':
      return <Gamepad2 className={className} />;
    case 'fa-broom':
      return <Sparkles className={className} />;
    case 'fa-list-check':
      return <ListChecks className={className} />;
    case 'fa-person-walking':
      return <Footprints className={className} />;
    case 'fa-ellipsis':
      return <MoreHorizontal className={className} />;
    case 'fa-star':
      return <Star className={className} />;
    default:
      return <Tag className={className} />;
  }
}
